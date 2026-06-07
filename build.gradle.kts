plugins {
    kotlin("jvm") version "2.4.0"
    kotlin("plugin.serialization") version "2.4.0"
    `java-library`
    id("maven-publish")
}

group = "top.colter.dynamic"
version = "0.0.6"

publishing {
    publications {
        create<MavenPublication>("maven") {
            groupId = "top.colter.dynamic"
            artifactId = "dynamic-bot-core"
            version = "0.0.6"

            from(components["kotlin"])
        }
    }
}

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
