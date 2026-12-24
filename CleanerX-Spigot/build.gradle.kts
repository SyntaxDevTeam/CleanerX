import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.attributes.java.TargetJvmVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm")
    id("com.gradleup.shadow")
    id("pl.syntaxdevteam.plugindeployer")
    kotlin("plugin.lombok")
}

repositories {
    maven("https://nexus.syntaxdevteam.pl/repository/maven-snapshots/") //SyntaxDevTeam
    maven("https://nexus.syntaxdevteam.pl/repository/maven-releases/") //SyntaxDevTeam
    mavenCentral()
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/") {
        name = "spigotmc-repo"
    }
    maven(url = "https://central.sonatype.com/repository/maven-snapshots/") {
        name = "central-snapshots"
    }
    maven("https://oss.sonatype.org/content/groups/public/") {
        name = "sonatype"
    }
    maven("https://repo.alessiodp.com/releases/") {
        name = "alessiodp"
    }
    maven {
        name = "faststatsReleases"
        url = uri("https://repo.faststats.dev/releases")
    }
}

dependencies {
    compileOnly(libs.spigot.api)
    compileOnly(libs.aether.api)
    compileOnly(libs.snakeyaml)
    compileOnly(libs.gson)
    compileOnly(libs.adventure.platform.bukkit) { isTransitive = false }
    compileOnly(libs.adventure.platform.api) { isTransitive = false }
    compileOnly(libs.adventure.platform.facet) { isTransitive = false }
    compileOnly(libs.adventure.json) { isTransitive = false }
    compileOnly(libs.adventure.gson) { isTransitive = false }
    compileOnly(libs.kyori.option)
    implementation(libs.syntaxcore) { isTransitive = false }
    compileOnly(libs.messagehandler.spigot)
    compileOnly(libs.punisherx)
    compileOnly(libs.flectone.pulse)
    implementation(libs.libby.bukkit)
    compileOnly(libs.faststats.bukkit)

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.guava)
    testImplementation(libs.spigot.api)
    testImplementation(libs.messagehandler.spigot)
    testImplementation(libs.mockk)
    testImplementation(libs.mockito.core)
    testImplementation(libs.mockito.inline)
    testImplementation(libs.mockito.kotlin)

    testImplementation(libs.faststats.bukkit)
}

// Build with JDK 25 for newer optional APIs, but emit Java 21-compatible classes.
val targetJavaVersion = 21
java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
        freeCompilerArgs.add("-Xjdk-release=21")
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(targetJavaVersion)
}

// Optional FlectonePulse API requires Java 25; it is not bundled.
listOf(
    configurations.compileClasspath,
    configurations.testCompileClasspath,
    configurations.testRuntimeClasspath
).forEach {
    it.configure { attributes.attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25) }
}

tasks {
    build {
        dependsOn("shadowJar")
    }
    test {
        useJUnitPlatform()
        jvmArgs("-XX:+EnableDynamicAgentLoading", "-Xshare:off")
    }
}

val runtimeLibraryVersions = mapOf(
    "adventureVersion" to libs.versions.adventure.spigot.get(),
    "adventurePlatformVersion" to libs.versions.adventure.platform.get(),
    "optionVersion" to libs.versions.kyori.option.get(),
    "messagehandlerVersion" to libs.versions.messagehandler.get(),
    "gsonVersion" to libs.versions.gson.get(),
    "snakeyamlVersion" to libs.versions.snakeyaml.get(),
    "aetherVersion" to libs.versions.aether.get(),
    "faststatsVersion" to libs.versions.faststats.get(),
)

tasks.processResources {
    // Default roles.yml (catalog templates), written next to the catalog by the Paper module.
    from(project(":CleanerX-Paper").tasks.named("generatePermissionCatalog", pl.syntaxdevteam.gradle.catalog.GeneratePermissionCatalog::class.java).flatMap { it.resources })
    val props = mapOf("version" to version, "description" to description)
    inputs.properties(props + runtimeLibraryVersions)
    filteringCharset = "UTF-8"
    filesMatching("plugin.yml") {
        expand(props)
    }
    filesMatching("spigot-libraries.yml") {
        expand(runtimeLibraryVersions)
    }
}

tasks.named<ShadowJar>("shadowJar") {
    archiveBaseName.set("CleanerX-Spigot")
    archiveClassifier.set("")
    archiveVersion.set(project.version.toString())
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    // The loader supplies Adventure from MessageHandler and the platform bridge.
    exclude("net/kyori/**", "META-INF/versions/*/net/kyori/**", "META-INF/services/net.kyori.*", "com/google/gson/**")

    mergeServiceFiles()

    filesMatching("META-INF/services/**") {
        duplicatesStrategy = DuplicatesStrategy.INCLUDE
    }

    filesMatching("META-INF/*.kotlin_module") {
        duplicatesStrategy = DuplicatesStrategy.INCLUDE
    }

    relocate("net.byteflux.libby", "pl.syntaxdevteam.cleanerx.libs.libby")

    dependencies {
        include(dependency("pl.syntaxdevteam:syntaxcore"))
        include(dependency("net.byteflux:libby-bukkit"))
        include(dependency("net.byteflux:libby-core"))
        include(dependency("org.jetbrains.kotlin:kotlin-stdlib"))
        include(dependency("org.jetbrains.kotlin:kotlin-stdlib-jdk7"))
        include(dependency("org.jetbrains.kotlin:kotlin-stdlib-jdk8"))
    }
}

plugindeployer {
    paper { dir = "/home/debian/server/Paper/26.2/plugins" } //ostatnia wersja dla Paper
    folia { dir = "/home/debian/server/Folia/26.1.2/plugins" } //ostatnia wersja dla Folia
    spigot { dir = "/home/debian/server/Spigot/26.2/plugins" } //ostatnia wersja dla Spigot
}
