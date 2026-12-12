plugins {
    application
    kotlin("jvm") version "2.4.21"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.snakeyaml:snakeyaml-engine:3.2")
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass = "io.github.sgrishchenko.karakum.localpuller.MainKt"
}
