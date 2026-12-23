import org.gradle.api.tasks.bundling.Zip

plugins {
    java
    jacoco
    id("com.diffplug.spotless") version "8.12.0"
}

group = "org.comixedproject"
version = providers.gradleProperty("version").get()

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(
            providers.gradleProperty("javaVersion").get().toInt()
        )
    }
}

repositories {
    mavenCentral()

    maven {
        name = "centralPortalSnapshots"
        url = uri("https://central.sonatype.com/repository/maven-snapshots/")

        mavenContent {
            snapshotsOnly()
        }
    }
}

configurations {
    create("provided")

    compileOnly {
        extendsFrom(configurations["provided"])
    }

    testImplementation {
        extendsFrom(configurations["provided"])
    }
}

dependencies {
    // Provided dependencies
    add("provided", "org.comixedproject:comixed-metadata:[5.0-SNAPSHOT,6.0)")
    add("provided", "com.fasterxml.jackson.core:jackson-annotations:2.23")

    // Lombok
    compileOnly("org.projectlombok:lombok:${property("lombokVersion")}")
    annotationProcessor("org.projectlombok:lombok:${property("lombokVersion")}")

    // Runtime dependencies
    implementation("org.springframework:spring-webflux:7.0.2")
    implementation("org.apache.logging.log4j:log4j-api:${property("log4jVersion")}")
    implementation("org.apache.logging.log4j:log4j-core:${property("log4jVersion")}")

    // Test dependencies
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.junit.jupiter:junit-jupiter-api:6.0.2")
    testImplementation("commons-lang:commons-lang:2.6")
    testImplementation("commons-io:commons-io:2.22.0")
    testImplementation("org.mockito:mockito-core:5.25.0")
    testImplementation("com.squareup.okhttp3:mockwebserver:5.5.1")
    testImplementation("io.netty:netty-handler:4.2.22.Final")
}

spotless {
    java {
        target("src/main/java/**/*.java", "src/test/java/**/*.java")
        googleJavaFormat("1.30.0")
    }
}

jacoco {
    toolVersion = "0.8.16"
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)

    reports {
        xml.required.set(true)
        html.required.set(true)
    }

    classDirectories.setFrom(
        files(
            classDirectories.files.map {
                fileTree(it) {
                    exclude(
                        "**/model/**",
                        "**/*Exception*",
                        "**/Abstract*"
                    )
                }
            }
        )
    )
}

tasks.check {
    dependsOn(tasks.jacocoTestReport)
}

val projectVersion = project.version.toString()

val generateJavaTemplates = tasks.register<Copy>("generateJavaTemplates") {
    from("src/main/java-templates")
    into(layout.buildDirectory.dir("generated/sources/java-templates/main"))

    filteringCharset = "UTF-8"

    filter { line ->
        line.replace("\${revision}", projectVersion)
    }
}

sourceSets {
    named("main") {
        java.srcDir(generateJavaTemplates)
    }
}

val gitLogOutput = providers.exec {
    workingDir(layout.projectDirectory)
    commandLine(
        "git",
        "log",
        "--date=format:%Y-%m-%d %H:%M:%S %z",
        "--format=%ad%x09%s%x09%an"
    )
}.standardOutput.asText

val generateChangelog = tasks.register("generateChangelog") {
    group = "build"
    description = "Generates the changelog from Git history."

    inputs.property("gitLog", gitLogOutput)
    outputs.file(layout.projectDirectory.file("CHANGELOG.md"))

    doLast {
        val entries = gitLogOutput.get()
            .lineSequence()
            .filter { it.isNotBlank() }
            .toList()

        val changelog = buildString {
            appendLine(
                "# Changelog for the ComiXed ComicVine Metadata Scraper v3.1-SNAPSHOT"
            )
            appendLine()

            entries.forEach { entry ->
                val fields = entry.split('\t', limit = 3)

                if (fields.size == 3) {
                    val (date, subject, author) = fields

                    val formattedSubject = subject.replace(
                        Regex("""(?:Bug|UPDATE|FIX|ADD|NEW|#) ?#?(\d+)""")
                    ) { match ->
                        val issue = match.groupValues[1]
                        """\[[#$issue]\(https://github.com/comixed/comixed/issues/$issue\)"""
                    }

                    appendLine("$date    $formattedSubject ($author)")
                }
            }
        }

        layout.projectDirectory.file("CHANGELOG.md")
            .asFile
            .writeText(changelog)
    }
}

val assemblyName = providers.gradleProperty("assemblyName").orElse("local")

tasks.register<Zip>("assembleDistribution") {
    dependsOn(tasks.jar, generateChangelog)

    val distributionDirectory = "comixed-metadata-comicvine-$projectVersion"

    archiveBaseName.set("comixed-metadata-comicvine")
    archiveVersion.set(projectVersion)
    archiveClassifier.set(assemblyName)
    destinationDirectory.set(layout.projectDirectory)

    into(distributionDirectory) {
        from(tasks.jar)

        from(
            "LICENSE",
            "README.md",
            "INSTALLATION.md",
            "CONTRIBUTORS.md",
            "CHANGELOG.md"
        )
    }
}
