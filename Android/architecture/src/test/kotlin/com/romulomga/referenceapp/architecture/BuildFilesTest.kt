package com.romulomga.referenceapp.architecture

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * O build segue a proposta Now in Android (itens 1, 2 e 4): a configuração mora nos convention plugins de
 * `build-logic/convention`, toda versão no `gradle/libs.versions.toml`, e a versão de loja leva o baseline profile
 * gerado. Lê os `*.gradle.kts` do projeto (os submódulos e as pastas geradas ficam de fora: são de outro repositório).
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

    @Test
    fun theStoreBuildHasItsProfile() {
        assertTrue("as abas não foram lidas", tabs(ROOT).size >= 4)

        val found = profileViolations(ROOT)

        assertEquals("\n" + found.joinToString("\n"), emptyList<String>(), found)
    }

    @Test
    fun aStoreBuildWithoutAProfileIsSeen() {
        val missing = planting(PROFILE_PROJECT, ::profileViolations)
        val foreign = planting(PROFILE_PROJECT + (PROFILE to "HSPLandroidx/compose/runtime/Composer;->start()V"), ::profileViolations)

        assertEquals(listOf("$PROFILE: store build without a baseline profile (./gradlew :app:generateReleaseBaselineProfile)"), missing)
        assertEquals(listOf("$PROFILE: the baseline profile has no rule of the app (Lcom/romulomga/referenceapp/)"), foreign)
    }

    @Test
    fun aTabWithoutAGeneratorIsSeen() {
        val found = planting(
            PROFILE_PROJECT + mapOf(
                PROFILE to APP_RULE,
                TABS to
                    "enum class TopLevelDestination {\n    ITEMS(ItemListKey, R.string.tab_items, { x }),\n    NEW_TAB(NewKey, R.string.x, { x });\n}"
            ),
            ::profileViolations
        )

        assertEquals(listOf("$TABS:3: tab without a baseline profile generator (NewTabBaselineProfile in benchmarks/)"), found)
    }

    @Test
    fun aStartupWithoutItsGeneratorIsSeen() {
        val found = planting(
            PROFILE_PROJECT + mapOf(PROFILE to APP_RULE, "$GENERATORS/StartupBaselineProfile.kt" to "rule.collect(PACKAGE) { openApp() }"),
            ::profileViolations
        )

        assertEquals(listOf("benchmarks/: no startup profile generator (includeInStartupProfile = true)"), found)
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

        /** O perfil que o plugin `androidx.baselineprofile` gera para o release, e que vai ao git. */
        const val PROFILE = "app/src/release/generated/baselineProfiles/baseline-prof.txt"

        const val TABS = "app/src/main/kotlin/com/romulomga/referenceapp/app/TopLevelDestination.kt"

        private const val GENERATORS = "benchmarks/src/main/kotlin/com/romulomga/referenceapp/benchmarks/baselineprofile"

        private const val APP_RULE = "HSPLcom/romulomga/referenceapp/app/MainActivity;->onCreate(Landroid/os/Bundle;)V"

        /** Um projeto que cumpre a regra, sem o perfil: cada teste planta o que muda. */
        private val PROFILE_PROJECT = mapOf(
            TABS to "enum class TopLevelDestination {\n    ITEMS(ItemListKey, R.string.tab_items, { x });\n}",
            "$GENERATORS/StartupBaselineProfile.kt" to "rule.collect(PACKAGE, includeInStartupProfile = true) { openApp() }",
            "$GENERATORS/ItemsBaselineProfile.kt" to "rule.collect(PACKAGE) { openApp() }"
        )

        /** As entradas do `TopLevelDestination` (`ITEMS(`), com a linha. */
        fun tabs(root: File): List<Pair<String, Int>> = root.resolve(TABS).readLines().withIndex().mapNotNull { (index, line) ->
            Regex("""^\s+([A-Z][A-Z_]*)\(""").find(line)?.let { it.groupValues[1] to index + 1 }
        }

        /**
         * A versão de loja leva o perfil: o arquivo existe e tem regras do pacote do app; o `:benchmarks` tem o gerador da
         * abertura (que também faz o startup profile) e um por aba (`ITEMS` → `ItemsBaselineProfile`).
         */
        fun profileViolations(root: File): List<String> {
            val found = mutableListOf<String>()
            val profile = root.resolve(PROFILE)

            if (!profile.isFile) {
                found += "$PROFILE: store build without a baseline profile (./gradlew :app:generateReleaseBaselineProfile)"
            } else if (profile.readLines().none { it.contains("Lcom/romulomga/referenceapp/") }) {
                found += "$PROFILE: the baseline profile has no rule of the app (Lcom/romulomga/referenceapp/)"
            }

            val generators = root.resolve("benchmarks/src").walkTopDown().filter {
                it.isFile && it.name.endsWith("BaselineProfile.kt")
            }.toList()

            if (generators.none { it.readText().contains("includeInStartupProfile = true") }) {
                found += "benchmarks/: no startup profile generator (includeInStartupProfile = true)"
            }

            for ((tab, line) in tabs(root)) {
                val name =
                    tab.lowercase().split('_').joinToString("") { word -> word.replaceFirstChar(Char::uppercase) } + "BaselineProfile"

                if (generators.none { it.name == "$name.kt" }) {
                    found +=
                        "$TABS:$line: tab without a baseline profile generator ($name in benchmarks/)"
                }
            }

            return found
        }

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

        private fun planting(files: Map<String, String>, check: (File) -> List<String> = ::violations): List<String> {
            val root = Files.createTempDirectory("BuildFilesProbe").toFile()

            try {
                files.forEach { (path, text) -> root.resolve(path).apply { parentFile.mkdirs() }.writeText(text) }

                return check(root)
            } finally {
                root.deleteRecursively()
            }
        }
    }
}
