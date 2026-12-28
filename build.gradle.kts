plugins {
    kotlin("jvm") version "2.4.10"
    id("com.gradleup.shadow") version "8.3.5"
    id("xyz.jpenilla.run-paper") version "3.0.2"
}

group = "net.halflove"
version = "2.0"

repositories {
    mavenCentral()

    // Spigot
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")

    // PlaceholderAPI
    maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")

    // Vault
    maven("https://jitpack.io")
}

dependencies {
    // Spigot
    compileOnly("org.spigotmc:spigot-api:26.1-R0.1-SNAPSHOT")

    // PAPI
    compileOnly("me.clip:placeholderapi:2.11.6")

    // Vault
    compileOnly("com.github.MilkBowl:VaultAPI:1.7")

    //Database
    implementation("com.j256.ormlite:ormlite-jdbc:6.1")
    compileOnly("com.j256.ormlite:ormlite-core:6.1")
    implementation("com.zaxxer:HikariCP:5.1.0")
    runtimeOnly("org.xerial:sqlite-jdbc:3.46.1.3")

    implementation(kotlin("stdlib"))
}

kotlin {
    jvmToolchain(25)
}

tasks {
    build {
        dependsOn(shadowJar)
    }

    processResources {
        val props = mapOf("version" to project.version.toString())
        inputs.properties(props)
        filteringCharset = "UTF-8"
        filesMatching(listOf("plugin.yml")) {
            expand(props)
        }
    }

    shadowJar {
        archiveClassifier.set("shaded")

        dependencies {
            include(dependency("org.jetbrains.kotlin:kotlin-stdlib:.*"))
            include(dependency("com.j256.ormlite:ormlite-core:.*"))
            include(dependency("com.j256.ormlite:ormlite-jdbc:.*"))
            include(dependency("com.zaxxer:HikariCP:.*"))
        }

        exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")

        // Copy compiled jar to test server
        doLast {
            copy {
                from(archiveFile)
                into("B:/Servers/Survival 1.21 Project/plugins/")
            }
        }
    }

    runServer {
        minecraftVersion("26.3")
        jvmArgs("-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005")
        pluginJars(shadowJar.flatMap { it.archiveFile })
    }
}