import me.modmuss50.mpp.ReleaseType

plugins {
    // This plugin applies the correct loom variant based on the Minecraft version
    id("dev.kikugie.loom-back-compat")
    id("me.modmuss50.mod-publish-plugin")
    alias(ft.plugins.default)
    alias(ft.plugins.fabric)
}

// DO NOT set group = ...!
version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "${sc.properties["mod.id"]}-fabric"

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    else -> JavaVersion.VERSION_17
}

// The oldest Fabric Loader whose bundled Mixin knows the mixin config's compatibilityLevel (JAVA_<requiredJava>):
// 0.12.0 ships Fabric Mixin 0.10.2 (up to JAVA_18), 0.15.10 Fabric Mixin 0.13.3 (JAVA_21), 0.17.0 Fabric Mixin 0.16.3
// (JAVA_25). The Minecraft version itself still asks for its own loader; this only keeps an older one from failing on
// the mixin config.
val minFabricLoader: String = when {
    requiredJava >= JavaVersion.VERSION_25 -> "0.17.0"
    requiredJava >= JavaVersion.VERSION_21 -> "0.15.10"
    else -> "0.12.0"
}

// This can be used for publishing on Modrinth and Curseforge
val compatibleVersions: List<String> = sc.properties.rawOrNull("mod", "mc_releases")
    ?.asList().orEmpty().map { it.toString() }

loom {
    fabricModJsonPath = rootProject.file("src/main/resources/fabric.mod.json") // Useful for interface injection

    decompilerOptions.named("vineflower") {
        options.put("mark-corresponding-synthetics", "1") // Adds names to lambdas - useful for mixins
    }

    runConfigs.all {
        preferGradleTask = true
        generateRunConfig = true
        runDirectory = rootProject.file("run") // Shares the run directory between versions
        jvmArguments.add("-Dmixin.debug.export=true") // Exports transformed classes for debugging
    }
}

fletchingTable {
    // Registers classes annotated with `@Mixin` in the mixin config
    mixins.configure(sourceSets.main) {
        mixin("effect_overload.mixins.json")
    }

    // Adds elements annotated with `@Entrypoint` to fabric.mod.json
    fabric.configure(sourceSets.main) {
    }

    // Converts language files in `assets/*/lang/` to Json
    lang.configure(sourceSets.main) {}
}

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")
    // Applies Mojang Mappings on obfuscated versions
    loomx.applyMojangMappings()

    // Use `mod{dependency type}` even on 26.1+ - loom-back-compat converts them
    modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
    /**
     * Only the Fabric API modules the mod uses (the full API is a big download per version): resource loading for the
     * lang files, icons and tags, and from 1.20.2 the networking API that delivers the stack packets.
     */
    fun fapi(vararg modules: String) {
        for (it in modules) modImplementation(fabricApi.module(it, sc.properties["deps.fabric_api"]))
    }
    fapi("fabric-api-base", "fabric-resource-loader-v0")
    if (sc.current.parsed >= "1.20.2") fapi("fabric-networking-api-v1")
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
    withType<ProcessResources>().configureEach {
        // The level follows the bytecode level: unlike Forge (build.forgegradle.gradle.kts), Fabric Loader brings its
        // own Mixin, and fabric.mod.json asks for a loader whose Mixin knows the level (minFabricLoader)
        val mixinJava = "JAVA_${requiredJava.majorVersion}"
        filesMatching("*.mixins.json") { expand("java" to mixinJava) }
    }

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
            put("fabricloader", minFabricLoader)
            put("java", requiredJava.majorVersion)
        }
        inputs.property("fabricloader", minFabricLoader)
        inputs.property("javaMajor", requiredJava.majorVersion)

        filesMatching("fabric.mod.json") { expand(props) }

        exclude("META-INF/neoforge.mods.toml", "META-INF/mods.toml", "pack.mcmeta")
    }

    // dev/fastbuild.py: the mod jar only (no sources jar, no checks)
    register("fastJar") {
        group = "build"
        description = "Builds only the mod jar"
        dependsOn(loomx.modJar)
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds mod jars and copies results to `build/libs/{mod version}/`"

        inputs.property("version", sc.properties["mod.version"])
        // loomx.mod(Sources)Jar returns the jar task for the applied loom variant
        from(loomx.modJar.flatMap { it.archiveFile }, loomx.modSourcesJar.flatMap { it.archiveFile })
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
    file = loomx.modJar.flatMap { it.archiveFile }
    additionalFiles.from(loomx.modSourcesJar.flatMap { it.archiveFile })
    displayName = "${sc.properties["mod.name"]} Fabric ${sc.properties["mod.version"]} for ${sc.current.version}"
    changelog = providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG-latest.md")).asText
    modLoaders.add("fabric")

    if (publishMr) modrinth {
        projectId = sc.properties["publish.modrinth_id"]
        accessToken = modrinthToken
        minecraftVersions.addAll(compatibleVersions)
        requires("fabric-api")
    }

    if (publishCf) curseforge {
        projectId = sc.properties["publish.curseforge_id"]
        accessToken = curseforgeToken
        minecraftVersions.addAll(compatibleVersions)
        client = true
        server = true
        requires("fabric-api")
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
