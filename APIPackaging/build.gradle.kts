plugins {
    id("java")
    id("com.gradleup.shadow") version ("9.3.0")
    id("maven-publish")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))

    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(8)
}

configurations.configureEach {
    if (isCanBeConsumed) {
        attributes {
            attribute(
                org.gradle.api.attributes.java.TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE,
                8
            )
        }
    }
}

val artifactName = parent!!.name

group = parent!!.group
version = parent!!.version

repositories {
    mavenCentral()
}

// Everything the Hytale build needs at runtime: Common, the Hytale classes and the libraries Hytale lacks.
val hytale by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
    // Hytale's server jar already has Gson and BSON, and its class loader prefers them.
    exclude(group = "com.google.code.gson")
    exclude(group = "org.mongodb", module = "bson-record-codec")
    attributes {
        attribute(org.gradle.api.attributes.java.TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
    }
}

val hytaleShadowJar = tasks.register<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("hytaleShadowJar") {
    group = "build"
    description = "Assembles the KCommon jar for Hytale servers"
    archiveFileName.set("${rootProject.name}-${project.version}-hytale.jar")
    archiveClassifier.set("hytale")
    configurations = listOf(hytale)
    mergeServiceFiles()
    relocate("org.yaml.snakeyaml", "com.golfing8.shade.org.yaml.snakeyaml")
    relocate("org.apache.commons.lang3", "com.golfing8.shade.org.apache.commons.lang3")
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "module-info.class", "META-INF/versions/*/module-info.class")
}

tasks {
    shadowJar {
        archiveFileName.set("${rootProject.name}-${project.version}.jar")
        // Mongo's record codec is Java 17-only and cannot be used by Java 8 consumers.
        exclude("org/bson/codecs/record/**")
        relocate("de.tr7zw.changeme.nbtapi", "de.tr7zw.kcommon.nbtapi")
        relocate("com.cryptomorin.xseries", "com.golfing8.shade.com.cryptomorin.xseries")
        relocate("com.tcoded.folialib", "com.golfing8.shade.com.tcoded.folialib")
        relocate("org.objectweb.asm", "com.golfing8.shade.org.objectweb.asm")
    }

    build {
        dependsOn("shadowJar")
        dependsOn(hytaleShadowJar)
    }
}

tasks.getByName<Test>("test") {
    useJUnitPlatform()
}

dependencies {
    implementation(project(":KCommon"))
    implementation(project(":NMS"))
    implementation(project(":v1_8"))
    implementation(project(":v1_20_4", configuration = "reobf"))
    implementation(project(":v1_21"))
    implementation(project(":v26_1"))
    implementation(project(":DialogMenus"))

    implementation(rootProject.libs.itemnbtapi)
    implementation(rootProject.libs.exp4j)
    implementation(rootProject.libs.expiringmap)

    implementation(rootProject.libs.adventure.platform)
    implementation(rootProject.libs.adventure.libraries)
    implementation(rootProject.libs.xseries) {
        isTransitive = false
    }

    implementation(rootProject.libs.mongo.sync)

    hytale(project(":Hytale"))
}

// Javadoc module detection requires project evaluation (so api module is detected)
gradle.projectsEvaluated {
    // -------------------------------------------------- //
    //                      Javadocs                      //
    // -------------------------------------------------- //
    // Take api, core
    //   The version specific implementation modules don't have public API or javadocs
    //   They are excluded to avoid Javadoc errors due to NMS references that javadoc can't handle
    val exportedProjects = listOf(
        project(":Common"),
        project(":KCommon"),
        project(":NMS"),
    )

    val aggregateJavadoc = tasks.register<Javadoc>("aggregateJavadoc") {
        val javaProjects = exportedProjects.filter { project ->
            project.plugins.hasPlugin("java")
        }

        // println("Generating Javadocs for projects (${javaProjects.size}): ${javaProjects.map { it.path }}")

        source(javaProjects.map { proj ->
            proj.extensions.getByType<SourceSetContainer>()["main"].allJava.matching {
                // Exclude classes that Javadoc can't handle, and that aren't needed in the docs
                exclude("**/WorldEdit6.java")
                exclude("**/WorldGuard6.java")
                exclude("**/WorldEdit7.java")
                exclude("**/WorldGuard7.java")
            }
        })
        classpath = files(javaProjects.map {
            it.extensions.getByType<SourceSetContainer>()["main"].compileClasspath
        })

        setDestinationDir(file("${layout.buildDirectory.get().asFile.absolutePath}/docs/aggregateJavadoc"))

        (options as StandardJavadocDocletOptions).apply {
            encoding = "UTF-8"
            charSet = "UTF-8"

            // Set window title and doc title
            windowTitle = "KCommon"
            docTitle = "KCommon ${rootProject.version} API"
        }
    }

    // Create the Javadoc JAR task (provides rich javadocs in IDEs)
    val aggregateJavadocJar = tasks.register<Jar>("aggregateJavadocJar") {
        group = "documentation"
        description = "Assembles a JAR archive containing the combined Javadocs"

        archiveClassifier.set("javadoc")
        from(aggregateJavadoc.get().destinationDir)

        dependsOn(aggregateJavadoc)
    }

    // Create the combined sources JAR (contains .java files) (provides fallback sources in IDEs)
    val aggregateSourcesJar = tasks.register<Jar>("aggregateSourcesJar") {
        group = "build"
        description = "Assembles sources JAR for all modules"

        val javaProjects = exportedProjects.filter {
            it.plugins.hasPlugin("java")
        }

        from(javaProjects.map {
            it.extensions.getByType<SourceSetContainer>()["main"].allSource
        })
        archiveClassifier.set("sources")
    }


    // -------------------------------------------------- //
    //                     publishing                     //
    // -------------------------------------------------- //
    tasks.publish.get().dependsOn(aggregateJavadocJar)
    tasks.publish.get().dependsOn(aggregateSourcesJar)
    publishing {
        publications {
            create<MavenPublication>("maven") {
                groupId = project.group.toString()
                artifactId = artifactName
                version = project.version.toString()

                from(components["shadow"])
                // Add both documentation artifacts
                artifact(tasks.named("aggregateJavadocJar")) // HTML documentation
                artifact(tasks.named("aggregateSourcesJar")) // Java source files
                artifact(tasks.named("shadowJar")) {
                    classifier = null
                }
                artifact(hytaleShadowJar) {
                    classifier = "hytale"
                }
            }
        }

        repositories {
            maven {
                // Pick release or snapshot URL depending on your setup
                url = uri(if (version.toString().endsWith("SNAPSHOT"))
                    "https://maven.mckore.com/snapshots/" else "https://maven.mckore.com/releases/")

                credentials {
                    username = project.findProperty("koreDevUsername")?.toString() ?: ""
                    password = project.findProperty("koreDevPassword")?.toString() ?: ""
                }
            }
        }
    }
}