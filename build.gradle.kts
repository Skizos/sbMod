plugins {
    java
    // Minecraft 26.x ships unobfuscated, so this is the non-remapping Loom: no mappings needed.
    id("net.fabricmc.fabric-loom") version "1.19.3"
    id("com.gradleup.shadow") version "9.6.1"
}

val mod_id: String by project
val mod_name: String by project
val mod_version: String by project
val maven_group: String by project
val update_repo: String by project
val minecraft_version: String by project
val loader_version: String by project
val fabric_api_version: String by project
val java_version: String by project
val moulconfig_version: String by project
val libautoupdate_version: String by project
val fabric_kotlin_version: String by project

version = mod_version
group = maven_group

base {
    archivesName.set(mod_name)
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(java_version.toInt()))
}

repositories {
    mavenCentral()
    maven("https://maven.notenoughupdates.org/releases/") { // MoulConfig
        content { includeGroupAndSubgroups("org.notenoughupdates") }
    }
    maven("https://repo.nea.moe/releases/") { // libautoupdate
        content { includeGroup("moe.nea") }
    }
}

val shadowImpl: Configuration by configurations.creating {
    configurations.implementation.get().extendsFrom(this)
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraft_version")
    implementation("net.fabricmc:fabric-loader:$loader_version")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabric_api_version")
    // MoulConfig is written in Kotlin; Fabric Language Kotlin provides the Kotlin runtime (SkyHanni requires it too).
    implementation("net.fabricmc:fabric-language-kotlin:$fabric_kotlin_version")

    // MoulConfig: the config GUI library used by NotEnoughUpdates and SkyHanni
    shadowImpl("org.notenoughupdates.moulconfig:modern-$minecraft_version:$moulconfig_version") {
        exclude("org.jetbrains.kotlin")
        exclude("org.jetbrains.kotlinx")
    }
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    // libautoupdate: the GitHub-release updater used by NotEnoughUpdates and SkyHanni
    shadowImpl("moe.nea:libautoupdate:$libautoupdate_version") {
        exclude(module = "gson") // Minecraft already ships gson
    }
}

loom {
    // Includes the entries MoulConfig needs (a shaded library's own access widener is not applied).
    accessWidenerPath.set(file("src/main/resources/sbmod.accesswidener"))
    runs {
        named("client") {
            runDir = "run"
        }
        removeIf { it.name == "server" }
    }
}

// Bake version / repo into a generated class so the updater knows what it is running.
val generateBuildInfo by tasks.registering {
    val outDir = layout.buildDirectory.dir("generated/buildinfo")
    val pkg = maven_group
    val props = mapOf("MOD_ID" to mod_id, "MOD_NAME" to mod_name, "VERSION" to mod_version, "UPDATE_REPO" to update_repo)
    inputs.properties(props)
    outputs.dir(outDir)
    doLast {
        val dir = outDir.get().asFile.resolve(pkg.replace('.', '/'))
        dir.mkdirs()
        val fields = props.entries.joinToString("\n") { (k, v) -> "    public static final String $k = \"$v\";" }
        dir.resolve("BuildInfo.java").writeText(
            "package $pkg;\n\npublic final class BuildInfo {\n$fields\n\n    private BuildInfo() {}\n}\n"
        )
    }
}
sourceSets.main { java.srcDir(generateBuildInfo) }

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(java_version.toInt())
}

tasks.processResources {
    val props = mapOf(
        "mod_id" to mod_id,
        "mod_name" to mod_name,
        "version" to mod_version,
        "minecraft_version" to minecraft_version,
        "loader_version" to loader_version,
        "fabric_api_version" to fabric_api_version,
        "fabric_kotlin_version" to fabric_kotlin_version,
        "update_repo" to update_repo,
    )
    inputs.properties(props)
    filesMatching("fabric.mod.json") { expand(props) }
}

tasks.shadowJar {
    destinationDirectory.set(layout.buildDirectory.dir("libs"))
    archiveClassifier.set("")
    configurations = listOf(shadowImpl)
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    exclude("META-INF/versions/**", "module-info.class", "META-INF/maven/**", "moulconfig.accesswidener", "META-INF/*.kotlin_module", "assets/moulconfig/test.xml")
    mergeServiceFiles()
    // Relocate shaded libraries so they never clash with SkyHanni's / NEU's copies.
    relocate("io.github.notenoughupdates.moulconfig", "$maven_group.deps.moulconfig")
    relocate("moe.nea.libautoupdate", "$maven_group.deps.libautoupdate")
}

tasks.test {
    useJUnitPlatform()
}

tasks.jar {
    archiveClassifier.set("nodeps")
    destinationDirectory.set(layout.buildDirectory.dir("badjars"))
}

tasks.assemble { dependsOn(tasks.shadowJar) }
