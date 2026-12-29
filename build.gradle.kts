import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinJvm
import com.vanniktech.maven.publish.SourcesJar

plugins {
    kotlin("jvm") version "2.4.0"
    kotlin("plugin.serialization") version "2.4.0"
    `java-library`
    id("com.vanniktech.maven.publish") version "0.36.0"
}

group = "top.colter.dynamic"
version = "0.0.10"


repositories {
    mavenLocal()
    mavenCentral()
    maven(url = "https://maven.pkg.jetbrains.space/public/p/compose/dev")
}

dependencies {
    api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    api("io.github.oshai:kotlin-logging-jvm:8.0.4")
    implementation("com.cronutils:cron-utils:9.2.1")

    testImplementation(kotlin("test"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
}

tasks.test {
    useJUnitPlatform()
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    explicitApi()
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        optIn.add("kotlin.time.ExperimentalTime")
        freeCompilerArgs.add("-Xjdk-release=17")
    }
    jvmToolchain(21)
}


mavenPublishing {
    publishToMavenCentral()
    signAllPublications()

    coordinates(
        groupId = "top.colter.dynamic",
        artifactId = "dynamic-bot-core",
        version = version.toString(),
    )

    configure(
        KotlinJvm(
            javadocJar = JavadocJar.Empty(),
            sourcesJar = SourcesJar.Sources(),
        ),
    )

    pom {
        name.set("dynamic-bot-core")
        description.set("dynamic-bot 主程序与插件共享的公共契约库")
        inceptionYear.set("2025")
        url.set("https://github.com/Colter23/dynamic-bot-core")

        licenses {
            license {
                name.set("The Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("repo")
            }
        }

        developers {
            developer {
                id.set("Colter23")
                name.set("Colter")
                url.set("https://github.com/Colter23")
            }
        }

        scm {
            url.set("https://github.com/Colter23/dynamic-bot-core")
            connection.set("scm:git:https://github.com/Colter23/dynamic-bot-core.git")
            developerConnection.set("scm:git:ssh://git@github.com/Colter23/dynamic-bot-core.git")
        }
    }
}
