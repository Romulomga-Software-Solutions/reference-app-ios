package com.romulomga.referenceapp.architecture

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * O build segue a proposta Now in Android (itens 1 e 2): a configuração mora nos convention plugins de
 * `build-logic/convention`, e toda versão no `gradle/libs.versions.toml`. Lê os `*.gradle.kts` do projeto (os
 * submódulos e as pastas geradas ficam de fora: são de outro repositório).
 */
class BuildFilesTest {
    @Test
    fun theBuildFollowsThePlugins() {
        assertTrue("a raiz do projeto Android está errada", ROOT.resolve("settings.gradle.kts").isFile)
        assertTrue(buildFiles(ROOT).any { it == "app/build.gradle.kts" })
        assertTrue(buildFiles(ROOT).any { it.startsWith("build-logic/") })

        val found = violations(ROOT)

        assertEquals("\n" + found.joinToString("\n"), emptyList<String>(), found)
    }

    @Test
    fun aSettingInAModuleIsSeen() {
        val found = planting(mapOf("feature/build.gradle.kts" to "android {\n    compileSdk = 37\n}\napply(from = \"x.gradle\")"))

        assertEquals(
            listOf(
                "feature/build.gradle.kts:2: build setting outside the convention plugins: compileSdk = 37",
                "feature/build.gradle.kts:4: build setting outside the convention plugins: apply(from = \"x.gradle\")"
            ),
            found
        )
    }

    @Test
    fun aBuildSrcFolderIsSeen() {
        val found = planting(mapOf("buildSrc/src/main/kotlin/Versions.kt" to "object Versions"))

        assertEquals(listOf("buildSrc/: build setting outside the convention plugins (buildSrc/ is not allowed)"), found)
    }

    @Test
    fun aVersionOutsideTheCatalogIsSeen() {
        val found = planting(
            mapOf(
                "app/build.gradle.kts" to "dependencies {\n    implementation(\"com.squareup.okhttp3:okhttp:5.5.1\")\n}",
                "settings.gradle.kts" to "plugins {\n    id(\"org.gradle.toolchains.foojay-resolver-convention\") version \"1.0.0\"\n}"
            )
        )

        assertEquals(
            listOf(
                "app/build.gradle.kts:2: version outside the catalog: implementation(\"com.squareup.okhttp3:okhttp:5.5.1\")",
                "settings.gradle.kts:2: version outside the catalog: id(\"org.gradle.toolchains.foojay-resolver-convention\") version \"1.0.0\""
            ),
            found
        )
    }

    /** O que o padrão escreve passa: o plugin pelo catálogo, a configuração que é só do app. */
    @Test
    fun theAllowedFormsPass() {
        val found = planting(
            mapOf(
                "app/build.gradle.kts" to """
                    |plugins {
                    |    alias(libs.plugins.referenceapp.android.application)
                    |}
                    |android {
                    |    namespace = "com.romulomga.referenceapp"
                    |    defaultConfig { applicationId = "com.romulomga.referenceapp" }
                    |}
                    |dependencies {
                    |    implementation(libs.okhttp)
                    |}
                """.trimMargin()
            )
        )

        assertEquals(emptyList<String>(), found)
    }

    companion object {
        /** `Android/`: o Gradle roda o teste com o `app/` como diretório atual. */
        val ROOT: File = File("..").canonicalFile

        /** De outro repositório (os submódulos) ou gerado. */
        private val SKIPPED = setOf("CoreKit-Android", "DSKit-Android", "build", ".gradle", ".kotlin")

        private const val SETTING = "build setting outside the convention plugins"

        private const val VERSION = "version outside the catalog"

        /** O que é do plugin: SDKs, Java, Kotlin e script aplicado de fora. O `build-logic` é o plugin, e fica de fora. */
        private val SETTING_PATTERN =
            Regex("""\b(compileSdk|minSdk|targetSdk|jvmToolchain|compileOptions|kotlinOptions)\b|\bapply\s*\(\s*from\b""")

        /** Uma coordenada com versão (`"grupo:artefato:1.2"`) ou um `version "x"` de plugin. */
        private val VERSION_PATTERN = Regex(""""[\w.-]+:[\w.-]+:[^"]+"|\bversion\s*\(?\s*"""")

        fun buildFiles(root: File): List<String> = root.walkTopDown()
            .onEnter { it == root || it.name !in SKIPPED }
            .filter { it.isFile && it.name.endsWith(".gradle.kts") }
            .map { it.relativeTo(root).invariantSeparatorsPath }
            .sorted()
            .toList()

        fun violations(root: File): List<String> {
            val found = mutableListOf<String>()

            if (root.resolve("buildSrc").exists()) found += "buildSrc/: $SETTING (buildSrc/ is not allowed)"

            for (path in buildFiles(root)) {
                root.resolve(path).readLines().forEachIndexed { index, line ->
                    val code = line.trim()

                    if (code.startsWith("//") || code.startsWith("*") || code.startsWith("/*")) return@forEachIndexed

                    if (!path.startsWith("build-logic/") &&
                        SETTING_PATTERN.containsMatchIn(code)
                    ) {
                        found += "$path:${index + 1}: $SETTING: $code"
                    }

                    if (VERSION_PATTERN.containsMatchIn(code)) found += "$path:${index + 1}: $VERSION: $code"
                }
            }

            return found.sorted()
        }

        private fun planting(files: Map<String, String>): List<String> {
            val root = Files.createTempDirectory("BuildFilesProbe").toFile()

            try {
                files.forEach { (path, text) -> root.resolve(path).apply { parentFile.mkdirs() }.writeText(text) }

                return violations(root)
            } finally {
                root.deleteRecursively()
            }
        }
    }
}
