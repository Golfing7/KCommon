
plugins {
    id("java")
    id("com.gradleup.shadow") version ("9.3.0")
    id("org.jetbrains.gradle.plugin.idea-ext") version "1.3"
    id("net.kyori.blossom") version "2.2.0"
    id("maven-publish")
}

repositories {
    mavenCentral()

    maven {
        name = "PlaceholderAPI"
        url = uri("https://repo.extendedclip.com/content/repositories/placeholderapi/")
    }

    maven {
        name = "JitPack"
        url = uri("https://jitpack.io")
    }

    maven {
        name = "matteodev"
        url = uri("https://maven.devs.beer/")
    }
    maven {
        name = "tcoded-releases"
        url = uri("https://repo.tcoded.com/releases")
    }
}

tasks {
    shadowJar {
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    }
}

dependencies {
    api(project(":Common"))
    testImplementation("net.techcable.tacospigot:WineSpigot:1.8.8-R0.2-SNAPSHOT")
    testImplementation("org.mockito:mockito-inline:4.11.0")
    testImplementation(rootProject.libs.junit.jupiter.api)
    testImplementation(rootProject.libs.junit.platform.launcher)
    testRuntimeOnly(rootProject.libs.junit.jupiter.engine)
    testRuntimeOnly(rootProject.libs.adventure.platform)
    testImplementation(project(":NMS"))
    testImplementation(rootProject.libs.mongo.sync)
    testImplementation(rootProject.libs.xseries)
    testImplementation(rootProject.libs.exp4j)

    compileOnly("net.techcable.tacospigot:WineSpigot:1.8.8-R0.2-SNAPSHOT")
    compileOnly(rootProject.libs.exp4j)
    compileOnly(rootProject.libs.xseries)
    compileOnly(rootProject.libs.mongo.sync)
    compileOnly(rootProject.libs.jedis)
    implementation(rootProject.libs.itemnbtapi)
    implementation("com.tcoded:FoliaLib:0.5.2")
    implementation("me.lucko:jar-relocator:1.7")
    implementation("org.bstats:bstats-bukkit:3.2.1")

    compileOnly(project(":NMS"))
    compileOnly("com.gmail.filoghost.holographicdisplays:holographicdisplays-api:2.4.0")
    compileOnly("com.github.decentsoftware-eu.decentholograms:decentholograms:2.9.5")
    compileOnly("me.clip:placeholderapi:2.11.6")
    compileOnly("com.github.MilkBowl:VaultAPI:1.7") //Vault
    compileOnly("beer.devs:itemsadder-api:4.0.17")
}

sourceSets {
    main {
        blossom {
            javaSources {
                setOf(
                    rootProject.libs.versions.xseries.get() to "xseries",
                    rootProject.libs.versions.mongo.get() to "mongo",
                    rootProject.libs.versions.jedis.get() to "jedis",
                    rootProject.libs.versions.commonspool.get() to "commonspool",
                    rootProject.libs.versions.slf4j.get() to "slf4j",
                    rootProject.libs.versions.jsonlib.get() to "jsonlib",
                    rootProject.libs.versions.exp4j.get() to "exp4j",
                    rootProject.libs.versions.expiringmap.get() to "expiringmap",
                    rootProject.libs.versions.adventure.platform.get() to "adventureplatform",
                    rootProject.libs.versions.adventure.libraries.get() to "adventurelibraries",
                    rootProject.libs.versions.itemnbtapi.get() to "itemnbtapi",
                    rootProject.version.toString() to "kcommon"
                ).forEach {
                    property("version_${it.second}", it.first)
                }
            }
            resources {
                property("version_kcommon", rootProject.version.toString())
            }
        }
    }
}

java {
    // Only needed to read ItemsAdder's Java 21 class files; output stays Java 8.
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(8)
}

configurations.configureEach {
    if (isCanBeResolved) {
        attributes {
            attribute(org.gradle.api.attributes.java.TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 21)
        }
    }
    if (isCanBeConsumed) {
        attributes {
            attribute(org.gradle.api.attributes.java.TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 8)
        }
    }
}

tasks.getByName<Test>("test") {
    useJUnitPlatform()
    // Tests keep running on Java 8 (WineSpigot, mockito-inline 4.11).
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(8)) })
}