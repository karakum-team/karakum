plugins {
    kotlin("multiplatform") version "2.5.0"
    kotlin("plugin.js-plain-objects") version "2.5.0"
}

repositories {
    mavenCentral()
}

kotlin {
    js {
        browser()

        compilerOptions {
            target = "es2015"
        }
    }

    sourceSets {
        jsMain {
            dependencies {
                api("org.jetbrains.kotlin-wrappers:kotlin-js:2026.12.2")
                api("org.jetbrains.kotlin-wrappers:kotlin-web:2026.12.2")

                npm("@tanstack/history", "^1.161.6")
            }
        }
    }
}
