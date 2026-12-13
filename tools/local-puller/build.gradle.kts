plugins {
    application
    kotlin("jvm") version "2.4.21"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.kohsuke:github-api:1.330")
    implementation("org.snakeyaml:snakeyaml-engine:3.2")
    implementation("org.slf4j:slf4j-api:2.0.17")
    runtimeOnly("ch.qos.logback:logback-classic:1.5.18")
    testImplementation(kotlin("test"))
    testImplementation("io.mockk:mockk:1.14.12")
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass = "io.github.sgrishchenko.karakum.localpuller.MainKt"
}
