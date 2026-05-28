plugins {
    kotlin("jvm") version "2.3.21"
    kotlin("plugin.serialization") version "2.3.21"
    `java-library`
    id("maven-publish")
}

group = "top.colter.dynamic"
version = "0.0.5"

publishing {
    publications {
        create<MavenPublication>("maven") {
            groupId = "top.colter.dynamic"
            artifactId = "dynamic-bot-core"
            version = "0.0.5"

            from(components["kotlin"])
        }
    }
}

repositories {
    mavenLocal()
    mavenCentral()
    maven(url = "https://maven.pkg.jetbrains.space/public/p/compose/dev")
}

val exposedVersion: String = "1.2.0"
dependencies {
    api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    implementation("org.jetbrains.exposed:exposed-core:$exposedVersion")
    implementation("org.jetbrains.exposed:exposed-jdbc:$exposedVersion")
    implementation("org.jetbrains.exposed:exposed-migration-jdbc:$exposedVersion")
//    implementation("org.jetbrains.exposed:exposed-crypt:$exposedVersion")
    implementation("org.jetbrains.exposed:exposed-dao:$exposedVersion")
    implementation("org.jetbrains.exposed:exposed-kotlin-datetime:$exposedVersion")
//    implementation("org.jetbrains.exposed:exposed-json:$exposedVersion")
//    implementation("org.jetbrains.exposed:exposed-money:$exposedVersion")
    implementation("org.xerial:sqlite-jdbc:3.49.1.0")

    implementation("org.apache.maven:maven-artifact:3.9.0")
    implementation("io.github.oshai:kotlin-logging-jvm:7.0.0")
    // https://mvnrepository.com/artifact/com.charleskorn.kaml/kaml
//    implementation("com.charleskorn.kaml:kaml:0.94.0"){
//        exclude("org.jetbrains.kotlinx", "kotlinx-serialization-core")
//    }

    implementation("com.fasterxml.jackson.core:jackson-databind:2.20.0")
    implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-yaml:2.20.0")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.20.0")
    implementation("com.cronutils:cron-utils:9.2.1")


//    implementation("org.ktorm:ktorm-core:4.1.1")
//    implementation("org.ktorm:ktorm-support-sqlite:4.1.1") // 可选，用于 SQLite 方言支持

    implementation("io.ktor:ktor-serialization-kotlinx-json:3.1.1")
    implementation(kotlin("reflect"))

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
