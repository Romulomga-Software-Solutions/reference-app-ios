// As regras de arquitetura do app (o `iOS/Tools/ArchitectureRules` do iOS): leem `app/src` como arquivos, sem compilar
// o app, então `./gradlew :architecture:test` roda em segundos (o hook do fim da tarefa do Claude Code). Texto pelo
// `ArchitectureCheck` do CoreKit-Android; estrutura pelo Konsist.
plugins {
    alias(libs.plugins.referenceapp.jvm.library)
    alias(libs.plugins.referenceapp.ktlint)
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.corekit.testing)
    testImplementation(libs.konsist)
}

tasks.withType<Test>().configureEach {
    // Os fontes que as regras leem são entradas do teste: mudar um .kt do app roda as regras de novo.
    inputs.dir(rootProject.file("app/src")).withPropertyName("appSources").withPathSensitivity(PathSensitivity.RELATIVE)
    val buildFiles = fileTree(rootDir) {
        include("**/*.gradle.kts", "gradle/libs.versions.toml")
        exclude("**/build/**", "CoreKit-Android/**", "DSKit-Android/**")
    }
    inputs.files(buildFiles).withPropertyName("buildFiles").withPathSensitivity(PathSensitivity.RELATIVE)
}
