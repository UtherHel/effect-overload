import me.modmuss50.mpp.ReleaseType
import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
    id("net.neoforged.moddev")
    id("me.modmuss50.mod-publish-plugin")
    alias(ft.plugins.default)
}

// DO NOT set group = ...!
version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "${sc.properties["mod.id"]}-neoforge"

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    else -> JavaVersion.VERSION_17
}

// This can be used for publishing on Modrinth and Curseforge
val compatibleVersions: List<String> = sc.properties.rawOrNull("mod", "mc_releases")
    ?.asList().orEmpty().map { it.toString() }

dependencies {
}

// NeoFormRuntime asks for log4j "2.11.+": a dynamic version that an offline build cannot resolve, so pin it
configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.apache.logging.log4j" && requested.version == "2.11.+") useVersion("2.11.2")
    }
}

neoForge {
    version = sc.properties["deps.neo_loader"]

    mods {
        register(sc.properties["mod.id"]) {
            sourceSet(sourceSets.main.get())
        }
    }

    runs {
        register("client") {
            gameDirectory = rootProject.file("run") // Shares the run directory between versions
            client()
        }

        register("server") {
            gameDirectory = rootProject.file("run")
            server()
        }
    }
}

fletchingTable {
    // Registers classes annotated with `@Mixin` in the mixin config
    mixins.configure(sourceSets.main) {
        mixin("effect_overload.mixins.json")
    }

    // Converts language files in `assets/*/lang/` to Json
    lang.configure(sourceSets.main) {}
}

java {
    withSourcesJar()
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava

    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        // JDK 17+ compiles every version (--release below), so no JDK 8 / 16 has to be installed
        languageVersion = JavaLanguageVersion.of(maxOf(requiredJava.majorVersion.toInt(), 17))
    }
}

tasks {
    processResources {
        fun MutableMap<String, String>.register(key: String, property: String) {
            val value: String = sc.properties[property]
            inputs.property(key, value)
            set(key, value)
        }

        val props = buildMap {
            register("id", "mod.id")
            register("name", "mod.name")
            register("version", "mod.version")
            register("minecraft", "mod.mc_compat")
            // neoforge.mods.toml's lower bound for NeoForge itself: the build compiled against, or deps.neo_loader_min
            // for a jar that also runs on an older line (the 1.20.6 jar on 20.5)
            put("loader", sc.properties.getOrNull("deps.neo_loader_min") ?: sc.properties["deps.neo_loader"])
        }
        inputs.property("loader", props.getValue("loader"))

        filesMatching("META-INF/neoforge.mods.toml") { expand(props) }
        // NeoForge before 20.5 still reads META-INF/mods.toml
        if (sc.current.parsed < "1.20.5") filesMatching("META-INF/neoforge.mods.toml") { name = "mods.toml" }

        // The level follows the bytecode level (JAVA_17 / 21 / 25). Unlike Forge, which needs a lower level than its
        // bytecode (build.forgegradle.gradle.kts), the Mixin of every NeoForge build here knows the level of its Java:
        // the self-test runs load this config on each variant (docs/VERSIONS.md)
        val mixinJava = "JAVA_${requiredJava.majorVersion}"
        filesMatching("*.mixins.json") { expand("java" to mixinJava) }

        exclude("fabric.mod.json", "*.ct", "META-INF/mods.toml", "pack.mcmeta")
    }

    named("createMinecraftArtifacts") {
        dependsOn("stonecutterGenerate")

        // NeoForge recompiling multiple versions in parallel can slow down the system
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }

    // dev/fastbuild.py: the mod jar only (no sources jar, no checks)
    register("fastJar") {
        group = "build"
        description = "Builds only the mod jar"
        dependsOn(jar)
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds mod jars and copies results to `build/libs/{mod version}/`"

        inputs.property("version", sc.properties["mod.version"])
        from(jar.flatMap { it.archiveFile }, named<Jar>("sourcesJar").flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${sc.properties["mod.version"]}"))
    }
}

publishMods {
    // The tokens are read only when a publish task asks for them, never while configuring a build
    val modrinthToken = providers.provider { env.fetchOrNull("MODRINTH_TOKEN") }
    val publishMr: Boolean = sc.properties.getAs("publish.modrinth")
    val curseforgeToken = providers.provider { env.fetchOrNull("CURSEFORGE_TOKEN") }
    val publishCf: Boolean = sc.properties.getAs("publish.curseforge")
    val releaseToken = providers.provider { env.fetchOrNull("GITHUB_TOKEN") }
    val publishRelease: Boolean = sc.properties.getAs("publish.github")

    // Only publish.dry_run decides; a live run with a missing token fails in checkPublishTokens (stonecutter.gradle.kts)
    // instead of silently turning every platform into a dry run
    dryRun = sc.properties.getAs<Boolean>("publish.dry_run")
    type = ReleaseType.of(sc.properties["publish.status"])
    file = tasks.jar.flatMap { it.archiveFile }
    additionalFiles.from(tasks.named<Jar>("sourcesJar").flatMap { it.archiveFile })
    displayName = "${sc.properties["mod.name"]} NeoForge ${sc.properties["mod.version"]} for ${sc.current.version}"
    changelog = providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG-latest.md")).asText
    modLoaders.add("neoforge")

    if (publishMr) modrinth {
        projectId = sc.properties["publish.modrinth_id"]
        accessToken = modrinthToken
        minecraftVersions.addAll(compatibleVersions)
    }

    if (publishCf) curseforge {
        projectId = sc.properties["publish.curseforge_id"]
        accessToken = curseforgeToken
        minecraftVersions.addAll(compatibleVersions)
        client = true
        server = true
    }

    if (publishRelease) github {
        accessToken = releaseToken
        parent(rootProject.tasks.named("publishGithub"))
    }
}

// Logs the publishing mode and stops a live run with a missing token before anything is uploaded. The publish tasks
// hold the access tokens: keep them out of the configuration cache
tasks.withType<me.modmuss50.mpp.PublishModTask>().configureEach {
    notCompatibleWithConfigurationCache("holds access tokens")
    dependsOn(rootProject.tasks.named("checkPublishTokens"))
}

// Every error of a version in one compile (javac otherwise stops at 100, or before attribution after a missing import)
tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.addAll(listOf("-Xmaxerrs", "10000", "-XDshould-stop.ifError=FLOW"))
    options.release = requiredJava.majorVersion.toInt()
}
