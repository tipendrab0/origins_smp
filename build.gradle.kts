plugins {
    id("java")
}

group = "com.server.origins"
version = "1.0.0"

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://maven.enginehub.org/repo/")                                    // WorldGuard + WorldEdit
    maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")    // PlaceholderAPI
}

dependencies {
    // Paper API — provides all Bukkit/Paper interfaces for plugin development
    compileOnly("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")

    // Annotations
    compileOnly("org.jetbrains:annotations:26.0.2")

    // Soft dependencies (compileOnly = available if present on the server at runtime)
    compileOnly("com.sk89q.worldguard:worldguard-bukkit:7.0.12")
    compileOnly("com.sk89q.worldedit:worldedit-bukkit:7.3.6")
    compileOnly("me.clip:placeholderapi:2.11.6")

    // ── Testing ──
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testImplementation("org.mockbukkit.mockbukkit:mockbukkit-v1.21:4.0.0")
    testImplementation("org.jetbrains:annotations:26.0.2")
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
        showStandardStreams = true
    }
}

tasks {
    compileJava {
        options.encoding = "UTF-8"
    }

    javadoc {
        options.encoding = "UTF-8"
    }

    processResources {
        filteringCharset = "UTF-8"
        filesMatching(listOf("paper-plugin.yml", "plugin.yml")) {
            expand(
                "version" to project.version,
                "group" to project.group
            )
        }
    }
}
