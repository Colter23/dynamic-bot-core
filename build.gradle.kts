plugins {
    kotlin("jvm") version "2.3.21"
    kotlin("plugin.serialization") version "2.3.21"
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
    api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    api("io.github.oshai:kotlin-logging-jvm:7.0.0")
    implementation("com.cronutils:cron-utils:9.2.1")

    testImplementation(kotlin("test"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    explicitApi()
    compilerOptions {
        optIn.add("kotlin.time.ExperimentalTime")
    }
    jvmToolchain(21)
}
