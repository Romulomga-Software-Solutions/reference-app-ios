package com.romulomga.referenceapp.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.dsl.TestExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension

/** O que todo módulo Android do app divide: SDKs, Java e o toolchain do Kotlin (o Kotlin do AGP 9 vem embutido). */
internal fun Project.configureApplication(extension: ApplicationExtension) {
    extension.apply {
        compileSdk = libs.intVersion("compileSdk")

        defaultConfig {
            minSdk = libs.intVersion("minSdk")
            targetSdk = libs.intVersion("targetSdk")
        }

        compileOptions {
            sourceCompatibility = javaVersion()
            targetCompatibility = javaVersion()
        }

        // Os testes de unidade leem os recursos (os textos do `strings.xml`) pelo Robolectric.
        testOptions {
            unitTests.isIncludeAndroidResources = true
        }
    }

    configureKotlin()
}

internal fun Project.configureLibrary(extension: LibraryExtension) {
    extension.apply {
        compileSdk = libs.intVersion("compileSdk")

        defaultConfig {
            minSdk = libs.intVersion("minSdk")
        }

        compileOptions {
            sourceCompatibility = javaVersion()
            targetCompatibility = javaVersion()
        }

        testOptions {
            unitTests.isIncludeAndroidResources = true
        }
    }

    configureKotlin()
}

/** O módulo de teste (`com.android.test`, o `:benchmarks`): roda num aparelho, sem teste de unidade. */
internal fun Project.configureTest(extension: TestExtension) {
    extension.apply {
        compileSdk = libs.intVersion("compileSdk")

        defaultConfig {
            minSdk = libs.intVersion("minSdk")
            targetSdk = libs.intVersion("targetSdk")
            testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }

        compileOptions {
            sourceCompatibility = javaVersion()
            targetCompatibility = javaVersion()
        }
    }

    configureKotlin()
}

internal fun Project.configureKotlin() {
    extensions.configure<KotlinProjectExtension> {
        jvmToolchain(libs.intVersion("java"))
    }
}

private fun Project.javaVersion(): JavaVersion = JavaVersion.toVersion(libs.intVersion("java"))
