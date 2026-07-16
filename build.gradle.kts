// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
    id("com.google.gms.google-services") version "4.5.0" apply false
}

// Configure Ktlint for all subprojects
subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")

    // Configure Ktlint to use the official Kotlin coding conventions
    configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        version.set("1.5.0")
        verbose.set(true)
        android.set(false)
        outputToConsole.set(true)
        coloredOutput.set(true)
        filter {
            exclude { element ->
                element.file.path.contains("/build/") ||
                    element.file.path.contains("/generated/") ||
                    element.file.path.contains("/google-services/")
            }
        }
    }

    // Apply Detekt and configure it to use our config file
    apply(plugin = "io.gitlab.arturbosch.detekt")
    configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
        config.setFrom(file("$rootDir/config/detekt/detekt.yml"))
        baseline = file("$rootDir/config/detekt/detekt-baseline.xml")
        buildUponDefaultConfig = true
        allRules = false
        parallel = true
        basePath = projectDir.absolutePath
    }
}
