import me.modmuss50.mpp.ReleaseType

plugins {
    id("net.neoforged.moddev") version "2.0.148" apply false
    id("net.neoforged.moddev.legacyforge") version "2.0.148" apply false
    id("net.minecraftforge.gradle") version "7.0.40" apply false
    id("net.minecraftforge.renamer") version "1.1.8" apply false
    id("me.modmuss50.mod-publish-plugin") version "2.2.1"
    id("co.uzzu.dotenv.gradle") version "4.0.0"
}

stonecutter active "1.20.1-fabric"

// See https://stonecutter.kikugie.dev/wiki/config/params
stonecutter parameters {
    val (version, loader) = current.project.split('-', limit = 2)

    // Makes version- and loader-specific properties apply from `stonecutter.properties.toml`
    properties {
        tags(version, loader)
    }

    // Adds constants to Stonecutter comments (i.e. for `//? if fabric {...`)
    constants {
        match(loader, "fabric", "neoforge", "forge")
    }

    swaps["mod_version"] = "\"${properties["mod.version"]}\";"
    swaps["minecraft"] = "\"${current.version}\";"

    replacements {
        string(current.parsed >= "1.21.11") {
            replace("ResourceLocation", "Identifier")
        }

        // renames in Minecraft that need no code of their own
        string(current.parsed >= "1.20.5") {
            replace("Operation.ADDITION", "Operation.ADD_VALUE")
            replace("Operation.MULTIPLY_BASE", "Operation.ADD_MULTIPLIED_BASE")
            replace("Operation.MULTIPLY_TOTAL", "Operation.ADD_MULTIPLIED_TOTAL")
        }

        string(current.parsed >= "1.21.5") {
            replace("MobEffects.MOVEMENT_SPEED", "MobEffects.SPEED")
            replace("MobEffects.DAMAGE_BOOST", "MobEffects.STRENGTH")
        }

        string(current.parsed >= "26.1") {
            replace("classTweaker v2 named", "classTweaker v2 official")
            replace("GuiGraphics", "GuiGraphicsExtractor")
        }

        string(current.parsed >= "26.2") {
            replace("isInstantenous", "isInstantaneous")
        }
    }
}

val publishDry: Boolean = sc.properties.getAs("publish.dry_run")
val publishRelease: Boolean = sc.properties.getAs("publish.github")

publishMods {
    // Only publish.dry_run decides: a live run with a missing token fails in checkPublishTokens
    dryRun = publishDry

    type = ReleaseType.of(sc.properties["publish.status"])
    version = sc.properties["mod.version"]
    displayName = "${sc.properties["mod.name"]} ${sc.properties["mod.version"]}"
    changelog = providers.fileContents(layout.projectDirectory.file("CHANGELOG-latest.md")).asText

    // The release itself; the jars are attached by publishGithub of every variant (parent(...) in build.*.gradle.kts).
    // publish.github = false: no GitHub release and no tag, even with GITHUB_TOKEN set
    if (publishRelease) github {
        // Read only when a publish task asks for it, never while configuring the build
        accessToken = providers.provider { env.fetchOrNull("GITHUB_TOKEN") }
        repository = "UtherHel/effect-overload"
        commitish = "main"
        tagName = "v${sc.properties["mod.version"]}"
        allowEmptyFiles = true
    }
}

// allowEmptyFiles is only there for the parent release: refuse to create it when no variant attaches its jars
if (publishRelease) tasks.named("publishGithub") {
    val graph = gradle.taskGraph
    doFirst {
        if (graph.allTasks.none { it.name == "publishGithub" && it.path != ":publishGithub" }) {
            throw GradleException("publishGithub of the root project would create a release with no files; run publishMods or the variants' publishGithub")
        }
    }
}

/**
 * Runs before every publish task (the variants' build scripts depend on it too): logs whether the run is a dry run and
 * where it goes, and fails a live run when a platform that is switched on has no token, instead of turning the whole
 * run (every platform) into a silent dry run. The tokens are looked up only when the task runs, and only whether each
 * one is set is kept, never its value.
 */
val checkPublishTokens = tasks.register("checkPublishTokens") {
    group = "publishing"
    description = "Logs the publishing mode and fails a live run with a missing token"
    notCompatibleWithConfigurationCache("reads the access tokens")

    val platforms = listOf(
        Triple("Modrinth", "publish.modrinth", "MODRINTH_TOKEN"),
        Triple("CurseForge", "publish.curseforge", "CURSEFORGE_TOKEN"),
        Triple("GitHub", "publish.github", "GITHUB_TOKEN"),
    ).filter { sc.properties.getAs<Boolean>(it.second) }
    val enabled = platforms.joinToString { it.first }.ifEmpty { "none" }
    val tokenSet = platforms.map { "${it.third} (${it.second} = true)" to providers.provider { env.fetchOrNull(it.third) != null } }
    val dry = publishDry

    doLast {
        if (dry) {
            logger.lifecycle("publishMods: DRY RUN (publish.dry_run = true), nothing is uploaded. Platforms: $enabled")
            return@doLast
        }
        val missing = tokenSet.filter { !it.second.get() }.map { it.first }
        if (missing.isNotEmpty()) throw GradleException(
            "publishMods: live run (publish.dry_run = false), but ${missing.joinToString()} is not set. " +
                "Nothing was published: set the token for this call, switch the platform off, or use publish.dry_run = true."
        )
        logger.lifecycle("publishMods: LIVE run (publish.dry_run = false) to $enabled")
    }
}
// The publish tasks hold the access tokens: keep them out of the configuration cache
tasks.withType<me.modmuss50.mpp.PublishModTask>().configureEach {
    notCompatibleWithConfigurationCache("holds access tokens")
    dependsOn(checkPublishTokens)
}

// -Ppublish.single: one variant per Gradle call, called in version order by the caller. The ordering would configure
// the variants before it, and a mix of their build scripts breaks Fletching Table (class loader clash)
if (!providers.gradleProperty("publish.single").isPresent) stonecutter tasks {
    order("publishModrinth")
    order("publishCurseforge")
}
