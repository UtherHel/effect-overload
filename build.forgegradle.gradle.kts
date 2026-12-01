import me.modmuss50.mpp.ReleaseType

// Forge 1.20.2+ through ForgeGradle 7 (ModDevGradle's legacyforge plugin stops at 1.20.1).
// Up to 1.20.4 Forge runs on SRG names: the jar is reobfuscated by Renamer Gradle and the mixins get a refmap.
// From 1.20.6 Forge runs on Mojang's names (from 26.1 Minecraft is not obfuscated at all): the jar ships as compiled.
plugins {
    `java-library`
    id("net.minecraftforge.gradle")
    id("net.minecraftforge.renamer")
    id("me.modmuss50.mod-publish-plugin")
    alias(ft.plugins.default)
}

// DO NOT set group = ...!
version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "${sc.properties["mod.id"]}-forge"

val legacy: Boolean = sc.current.parsed < "1.20.5"
val obfuscated: Boolean = sc.current.parsed < "26.1"

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    else -> JavaVersion.VERSION_17
}

val compatibleVersions: List<String> = sc.properties.rawOrNull("mod", "mc_releases")
    ?.asList().orEmpty().map { it.toString() }

repositories {
    minecraft.mavenizer(this)
    maven(fg.forgeMaven)
    maven(fg.minecraftLibsMaven)
}

if (obfuscated) minecraft {
    mappings("official", sc.current.version)
}

dependencies {
    implementation(minecraft.dependency("net.minecraftforge:forge:${sc.properties["deps.forge_loader"]}"))
    if (legacy) annotationProcessor("org.spongepowered:mixin:0.8.7:processor")
    compileOnly("org.jetbrains:annotations:24.1.0")
}

// The mod jar: renamed to SRG up to 1.20.4, the plain jar after
val (modJar: TaskProvider<*>, modJarFile: Provider<RegularFile>) = if (legacy) {
    renamer.enableMixinRefmaps {
        config("effect_overload.mixins.json")
        refMap = "effect_overload.refmap.json"
    }
    renamer.mappings(minecraft.dependency.toSrg)
    tasks.jar { archiveClassifier = "dev" }
    renamer.classes(tasks.named<Jar>("jar")) {
        archiveClassifier = ""
        mappings(renamer.mixin.generatedMappings)
    }
    val rename = tasks.named<net.minecraftforge.renamer.gradle.RenameJar>("renameJar")
    rename to rename.flatMap { it.output }
} else {
    val jar = tasks.named<Jar>("jar")
    jar to jar.flatMap { it.archiveFile }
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
        languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion.toInt())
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
            // mods.toml's lower bound for Forge itself: the Forge build compiled against, without the Minecraft prefix
            put("loader", sc.properties["deps.forge_loader"].substringAfter('-'))
        }
        inputs.property("loader", props.getValue("loader"))

        filesMatching("META-INF/mods.toml") { expand(props) }

        // The level only sets the minimum: Forge 1.20.6 ships Mixin 0.8.5, which knows no JAVA_21, and Forge 26.x a
        // Mixin that knows no JAVA_25
        val mixinJava = if (sc.current.parsed < "1.21") "JAVA_17" else "JAVA_21"
        inputs.property("mixinJava", mixinJava)
        val refmap = legacy // a local: the configuration cache cannot keep a reference to the script
        filesMatching("*.mixins.json") {
            expand("java" to mixinJava)
            if (refmap) filter { if (it == "{") """{ "refmap": "effect_overload.refmap.json",""" else it }
        }

        exclude("fabric.mod.json", "*.ct", "META-INF/neoforge.mods.toml")
    }

    jar {
        manifest.attributes("MixinConfigs" to "effect_overload.mixins.json")
    }

    // dev/fastbuild.py: the mod jar only (no sources jar, no checks)
    register("fastJar") {
        group = "build"
        description = "Builds only the mod jar"
        dependsOn(modJar)
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds mod jars and copies results to `build/libs/{mod version}/`"

        inputs.property("version", sc.properties["mod.version"])
        from(modJarFile, named<Jar>("sourcesJar").flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${sc.properties["mod.version"]}"))
    }

    named("assemble") { dependsOn(modJar) }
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
    file = modJarFile
    additionalFiles.from(tasks.named<Jar>("sourcesJar").flatMap { it.archiveFile })
    displayName = "${sc.properties["mod.name"]} Forge ${sc.properties["mod.version"]} for ${sc.current.version}"
    changelog = providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG-latest.md")).asText
    modLoaders.add("forge")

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
