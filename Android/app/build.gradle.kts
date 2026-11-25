plugins {
    alias(libs.plugins.referenceapp.android.application)
    alias(libs.plugins.referenceapp.compose)
    alias(libs.plugins.referenceapp.hilt)
    alias(libs.plugins.referenceapp.ktlint)
    alias(libs.plugins.referenceapp.lint)
    alias(libs.plugins.referenceapp.roborazzi)
    alias(libs.plugins.referenceapp.baselineprofile)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.room)
}

// O google-services.json vem do console do Firebase e fica fora do git (o GoogleService-Info.plist do iOS também). Sem
// ele o app compila e roda sem Firebase: o `FirebaseMonitoring` do CoreKit devolve o destino nulo.
if (file("google-services.json").exists()) {
    pluginManager.apply(libs.plugins.google.services.get().pluginId)
    pluginManager.apply(libs.plugins.firebase.crashlytics.get().pluginId)
}

android {
    namespace = "com.romulomga.referenceapp"

    defaultConfig {
        applicationId = "com.romulomga.referenceapp"
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Sem chave de loja no esqueleto: o release local assina com a de debug, só para o R8 rodar e o APK instalar.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    // O app é só pt-BR e os textos dele moram em `res/values`. Ficam no APK o padrão e o pt-BR de cada biblioteca, e a
    // tela fixa a língua em pt-BR (`useAppLocale`), então cada uma lê o próprio `values-pt-rBR`.
    androidResources {
        localeFilters += "pt-rBR"
    }

    // Sem o corte por língua do App Bundle: com ele, a Play só entrega a um aparelho em inglês o padrão em inglês, e o
    // pt-BR que a tela fixa não estaria instalado.
    bundle {
        language {
            enableSplit = false
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    // Os geradores do perfil (abertura e cada aba) moram no `:benchmarks`.
    baselineProfile(project(":benchmarks"))

    implementation(libs.dskit.components)
    implementation(libs.dskit.seed)
    lintChecks(libs.dskit.lint)

    implementation(libs.corekit.core)
    implementation(libs.corekit.compose)
    implementation(libs.corekit.database)
    implementation(libs.corekit.network)
    implementation(libs.corekit.sync)
    implementation(libs.corekit.firebase)
    testImplementation(libs.corekit.testing)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    implementation(libs.compose.ui)
    implementation(libs.compose.material3)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.okhttp.bom))
    implementation(libs.okhttp)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
