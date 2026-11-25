plugins {
    alias(libs.plugins.referenceapp.android.test)
    alias(libs.plugins.referenceapp.baselineprofile)
    alias(libs.plugins.referenceapp.ktlint)
}

// Os geradores do baseline profile e as medições (macrobenchmark), rodando contra o `:app` num aparelho conectado.
android {
    namespace = "com.romulomga.referenceapp.benchmarks"
    targetProjectPath = ":app"

    // O APK de teste e o app medido são processos separados: o teste não se instala dentro do app.
    experimentalProperties["android.experimental.self-instrumenting"] = true
}

dependencies {
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.test.uiautomator)
    implementation(libs.androidx.test.ext.junit)
}
