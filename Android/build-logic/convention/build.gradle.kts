plugins {
    `kotlin-dsl`
}

group = "com.romulomga.referenceapp.buildlogic"

kotlin {
    jvmToolchain(libs.versions.java.get().toInt())
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.roborazzi.gradlePlugin)
    compileOnly(libs.baselineprofile.gradlePlugin)
}

tasks {
    validatePlugins {
        enableStricterValidation = true
        failOnWarning = true
    }
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = libs.plugins.referenceapp.android.application.get().pluginId
            implementationClass = "AndroidApplicationConventionPlugin"
        }

        register("androidLibrary") {
            id = libs.plugins.referenceapp.android.library.get().pluginId
            implementationClass = "AndroidLibraryConventionPlugin"
        }

        register("androidTest") {
            id = libs.plugins.referenceapp.android.test.get().pluginId
            implementationClass = "AndroidTestConventionPlugin"
        }

        register("jvmLibrary") {
            id = libs.plugins.referenceapp.jvm.library.get().pluginId
            implementationClass = "JvmLibraryConventionPlugin"
        }

        register("compose") {
            id = libs.plugins.referenceapp.compose.get().pluginId
            implementationClass = "ComposeConventionPlugin"
        }

        register("hilt") {
            id = libs.plugins.referenceapp.hilt.get().pluginId
            implementationClass = "HiltConventionPlugin"
        }

        register("ktlint") {
            id = libs.plugins.referenceapp.ktlint.get().pluginId
            implementationClass = "KtlintConventionPlugin"
        }

        register("lint") {
            id = libs.plugins.referenceapp.lint.get().pluginId
            implementationClass = "LintConventionPlugin"
        }

        register("roborazzi") {
            id = libs.plugins.referenceapp.roborazzi.get().pluginId
            implementationClass = "RoborazziConventionPlugin"
        }

        register("baselineprofile") {
            id = libs.plugins.referenceapp.baselineprofile.get().pluginId
            implementationClass = "BaselineProfileConventionPlugin"
        }
    }
}
