import org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_2_4
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

plugins {
    `kotlin-dsl`
    alias(libs.plugins.gradlePluginPublish)
}

dependencies {
    api(libs.gradlePlugins.kotlin)
    api(libs.gradlePlugins.jsPlainObjects)

    testImplementation(libs.kotlin.test)
}

kotlin {
    jvmToolchain(21)
}

tasks.withType<KotlinJvmCompile> {
    compilerOptions {
        apiVersion = KOTLIN_2_4
        languageVersion = KOTLIN_2_4
        // allWarningsAsErrors = true
    }
}

gradlePlugin {
    website = "https://github.com/karakum-team/karakum"
    vcsUrl = "https://github.com/karakum-team/karakum"

    val karakum by plugins.creating {
        id = "io.github.sgrishchenko.karakum"
        displayName = "Karakum Plugin"
        description = "Converter of TypeScript declaration files to Kotlin declarations"
        tags = listOf("kotlin", "typescript")
        implementationClass = "io.github.sgrishchenko.karakum.gradle.plugin.KarakumPlugin"
    }
}

publishing {
    publications {
        withType<MavenPublication>().configureEach {
            pom {
                licenses {
                    license {
                        name = "The Apache License, Version 2.0"
                        url = "https://www.apache.org/licenses/LICENSE-2.0.txt"
                    }
                }
            }
        }
    }
}

tasks.processResources {
    val nodeVersion: String? by project
    val ktlintVersion: String? by project
    val arrowKtVersion: String? by project

    val properties = mapOf(
        "karakumVersion" to version,
        "nodeVersion" to nodeVersion,
        "ktlintVersion" to ktlintVersion,
        "arrowKtVersion" to arrowKtVersion,
    )

    inputs.properties(properties)

    expand(properties)
}
