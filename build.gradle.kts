plugins {
    java
    id("com.modrinth.minotaur") version "2.8.7"
    id("me.modmuss50.mod-publish-plugin") version "0.8.4"
}

group = "dev.salyvn"
version = "3.2.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.helpch.at/releases/")
    maven("https://mvn.lumine.io/repository/maven-public/")
    maven("https://nexus.phoenixdevt.fr/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")
    compileOnly("me.clip:placeholderapi:2.12.3")
    compileOnly("io.lumine:Mythic-Dist:5.13.0")
    compileOnly("net.Indyuce:MMOItems-API:6.10.1-SNAPSHOT")
    compileOnly("io.lumine:MythicLib-dist:1.7.1-SNAPSHOT")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(21)
}

tasks.processResources {
    val props = mapOf("project.version" to project.version.toString())
    inputs.properties(props)
    filesMatching("plugin.yml") {
        filter { line -> line.replace("\${project.version}", project.version.toString()) }
    }
}

val supportedGameVersions = listOf(
    "1.21", "1.21.1", "1.21.2", "1.21.3", "1.21.4", "1.21.5",
    "1.21.6", "1.21.7", "1.21.8", "1.21.9", "1.21.10", "1.21.11", "26.1"
)

val latestChangelog: String = file("docs/CHANGELOG.md").let { changelogFile ->
    if (!changelogFile.exists()) {
        "SLBossSpawner v${project.version}"
    } else {
        val lines = changelogFile.readLines()
        val start = lines.indexOfFirst { it.startsWith("## [") }
        if (start < 0) {
            "SLBossSpawner v${project.version}"
        } else {
            val end = lines.drop(start + 1).indexOfFirst { it.startsWith("## [") }
            val section = if (end < 0) lines.drop(start + 1) else lines.subList(start + 1, start + 1 + end)
            section.joinToString("\n").trim().ifEmpty { "SLBossSpawner v${project.version}" }
        }
    }
}

modrinth {
    token.set(System.getenv("MODRINTH_TOKEN") ?: "")
    projectId.set("yl6DRGd1")
    versionNumber.set(project.version.toString())
    versionName.set("SLBossSpawner v${project.version}")
    versionType.set("release")
    uploadFile.set(tasks.jar)
    gameVersions.addAll(supportedGameVersions)
    loaders.addAll("paper", "purpur", "spigot")
    changelog.set(latestChangelog)
    syncBodyFrom.set(rootProject.file("README.md").readText())
    dependencies {
        optional.project("placeholderapi")
    }
}

publishMods {
    file.set(tasks.jar.flatMap { it.archiveFile })
    changelog.set(latestChangelog)
    type.set(STABLE)
    displayName.set("SLBossSpawner v${project.version}")
    modLoaders.addAll("paper", "purpur", "spigot")

    modrinth {
        accessToken.set(providers.environmentVariable("MODRINTH_TOKEN"))
        projectId.set("yl6DRGd1")
        minecraftVersions.addAll(supportedGameVersions)
    }

    github {
        accessToken.set(providers.environmentVariable("GITHUB_TOKEN"))
        repository.set(providers.environmentVariable("GITHUB_REPOSITORY").orElse("SalyyS1/SLBossSpawner"))
        commitish.set("main")
        tagName.set("v${project.version}")
    }
}
