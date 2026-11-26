package com.romulomga.referenceapp.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.container.KoScope
import io.github.romulomga.corekit.testing.ArchitectureCheck
import io.github.romulomga.corekit.testing.ArchitectureRule
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * As regras de estrutura e as de texto baratas (os arquivos de `.claude/rules/android`, "garantido: `:architecture`"):
 * a fronteira entre features e o domínio pelo Konsist, o texto linha a linha pelo `ArchitectureCheck`. Cada uma tem a
 * violação plantada que a prova, e a baseline só diminui: uma entrada que deixou de acontecer também falha.
 */
class NewRulesTest {

    private val sources = File("../app/src/main/kotlin/com/romulomga/referenceapp")
    private val tests = File("../app/src/test/kotlin/com/romulomga/referenceapp")

    @Test
    fun theRulesSeeTheSources() {
        assertTrue(sources.resolve("feature").walkTopDown().count { it.name.endsWith("ViewModel.kt") } >= 5)
        assertTrue(TEXT_RULES.size >= 5)
        // Os escopos do Konsist leem arquivos de verdade: um caminho errado passaria em toda regra sem ler nada.
        assertTrue(Konsist.scopeFromDirectory("app/src/main/kotlin/com/romulomga/referenceapp/feature").files.size >= 10)
        assertTrue(Konsist.scopeFromDirectory("app/src/main/kotlin/com/romulomga/referenceapp/domain").classes().isNotEmpty())
    }

    @Test
    fun theSourcesFollowTheTextRules() {
        val found = ArchitectureCheck.violations(sources, RULES)

        assertEquals("\n" + found.joinToString("\n") { "$it\n  Faça: ${fixFor(it)}" }, emptyList<String>(), found)
    }

    @Test
    fun everyTextRuleCatchesAPlantedViolation() {
        val root = Files.createTempDirectory("TextRulesProbe").toFile()
        val planted = mapOf(
            "feature/a/AViewModel.kt" to "val name = user!!.name",
            "feature/d/DScreen.kt" to "val tint = Color(0xFFD0212E)",
            "feature/e/EScreen.kt" to "Text(\"a\", fontSize = 14.sp)",
            "feature/f/FScreen.kt" to "Modifier.padding(16.dp)",
            "feature/g/GScreen.kt" to "Icon(Icons.Filled.Share, null)"
        )
        planted.forEach { (path, text) -> root.resolve(path).apply { parentFile.mkdirs() }.writeText(text + "\n") }

        assertEquals(planted.keys, ArchitectureCheck.violations(root, RULES).map { it.substringBefore(":") }.toSet())
        root.deleteRecursively()
    }

    @Test
    fun theAllowedFormsPass() {
        val root = Files.createTempDirectory("TextRulesAllowed").toFile()
        root.resolve("designsystem/Theme.kt").apply { parentFile.mkdirs() }
            .writeText("val red = Color(0xFFD0212E)\nval body = 14.sp\nModifier.padding(16.dp)\n")
        root.resolve("feature/a/AScreen.kt").apply { parentFile.mkdirs() }
            .writeText("Modifier.padding(DSSpacing.md)\nIcon(DSIcons.share, null)\nval x = a != b\n")

        assertEquals(emptyList<String>(), ArchitectureCheck.violations(root, RULES))
        root.deleteRecursively()
    }

    // MARK: toda ViewModel tem o seu teste

    @Test
    fun everyViewModelHasItsTest() {
        val missing = sources.resolve("feature").walkTopDown().filter { it.name.endsWith("ViewModel.kt") }
            .map { it.relativeTo(sources).path }
            .filterNot { tests.resolve(it.replace("ViewModel.kt", "ViewModelTest.kt")).isFile }
            .toList()

        assertEquals(
            "crie o <X>ViewModelTest.kt no espelho de app/src/test (o teste da tela mora no caminho dela)",
            emptyList<String>(),
            missing
        )
    }

    // MARK: o domínio só declara valores

    @Test
    fun theDomainDeclaresOnlyValues() {
        val classes = Konsist.scopeFromDirectory("app/src/main/kotlin/com/romulomga/referenceapp/domain").classes()
        val plain = classes.filterNot { it.hasDataModifier || it.hasEnumModifier || it.hasSealedModifier || it.hasValueModifier }

        assertEquals(
            "domain/ declara data class, enum, sealed, value class ou object: um modelo de negócio é valor",
            emptyList<String>(),
            plain.map { it.name }
        )
    }

    // MARK: cancelamento num catch largo

    @Test
    fun aSuspendCatchNeverSwallowsTheCancellation() {
        assertEquals(
            "Em função suspend, um catch de Exception/Throwable vem depois de `catch (e: CancellationException) { throw e }`.",
            emptyList<String>(),
            swallowedCancellations(sources)
        )
    }

    @Test
    fun theCancellationRuleCatchesABroadCatchInASuspendFunction() {
        val root = Files.createTempDirectory("CancellationProbe").toFile()
        root.resolve("data/A.kt").apply { parentFile.mkdirs() }.writeText(
            "suspend fun load() {\n    try {\n        call()\n    } catch (error: Exception) {\n        log(error)\n    }\n}\n"
        )
        root.resolve("data/B.kt").writeText(
            "suspend fun load() {\n    try {\n        call()\n    } catch (cancelled: CancellationException) {\n        throw cancelled\n" +
                "    } catch (error: Exception) {\n        log(error)\n    }\n}\nfun plain() {\n    try { x() } catch (e: Exception) { }\n}\n"
        )

        assertEquals(listOf("data/A.kt:4"), swallowedCancellations(root))
        root.deleteRecursively()
    }

    // MARK: fronteira entre features (Konsist)

    @Test
    fun featuresDoNotReachIntoEachOther() {
        val crossing = crossFeatureTypes(Konsist.scopeFromDirectory("app/src/main/kotlin/com/romulomga/referenceapp/feature"))

        assertEquals(
            "Um tipo de feature/<a>/ usado em feature/<b>/ (chaves de navegação incluídas). Faça: suba o tipo para " +
                "domain/, designsystem/ ou core/. Entrada velha da baseline: remova.",
            emptySet<String>() to emptySet<String>(),
            (crossing - CROSS_FEATURE_BASELINE) to (CROSS_FEATURE_BASELINE - crossing)
        )
    }

    private fun crossFeatureTypes(scope: KoScope): Set<String> {
        val featureOf = { path: String -> path.substringAfter("/feature/").substringBefore("/") }
        val owners = mutableMapOf<String, MutableSet<String>>()
        val declared = mutableMapOf<String, MutableSet<String>>()

        scope.files.forEach { file ->
            val feature = featureOf(file.path)
            val visible = file.classes(includeNested = false).filterNot { it.hasPrivateModifier }.map { it.name } +
                file.objects(includeNested = false).filterNot { it.hasPrivateModifier }.map { it.name } +
                file.interfaces(includeNested = false).filterNot { it.hasPrivateModifier }.map { it.name }
            visible.forEach { owners.getOrPut(it) { mutableSetOf() }.add(feature) }
            val all = file.classes(includeNested = true).map { it.name } + file.objects(includeNested = true).map { it.name } +
                file.interfaces(includeNested = true).map { it.name }
            declared.getOrPut(feature) { mutableSetOf() }.addAll(all)
        }

        val crossing = mutableSetOf<String>()
        scope.files.forEach { file ->
            val feature = featureOf(file.path)
            val own = declared[feature].orEmpty()
            WORD.findAll(file.text).map { it.value }.toSet().forEach { word ->
                val homes = owners[word] ?: return@forEach
                if (feature !in homes && word !in own) crossing += "$word <- $feature"
            }
        }
        return crossing
    }

    companion object {
        private val WORD = Regex("""\b[A-Z]\w*\b""")

        /**
         * Os tipos que uma feature usa de outra, congelados para o time decidir; o esqueleto não tem nenhum. Uma entrada
         * por tipo e por feature que o usa ("Tipo <- FeatureQueUsa"): um uso novo de um tipo da lista falha.
         */
        val CROSS_FEATURE_BASELINE = emptySet<String>()

        /** Uma linha de `text-rules.tsv`: o mesmo arquivo que o hook antes de gravar lê. */
        data class TextRule(val name: String, val scope: String, val pattern: String, val fix: String)

        val TEXT_RULES: List<TextRule> = NewRulesTest::class.java.getResource("/text-rules.tsv")!!.readText().lines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { line -> line.split("\t").let { TextRule(it[0], it[1], it[2], it[3]) } }

        val RULES = TEXT_RULES.map { rule ->
            val outside = rule.scope.removePrefix("!")
            ArchitectureRule(rule.name, { path -> rule.scope == "all" || !path.startsWith(outside) }, rule.pattern)
        }

        private val FIXES = TEXT_RULES.associate { it.name to it.fix }

        fun fixFor(violation: String): String = FIXES.entries.firstOrNull { violation.contains(": ${it.key}:") }?.value ?: "veja a regra"

        /** `catch (… Exception|Throwable)` numa função `suspend` sem um `catch (… CancellationException)` antes. */
        fun swallowedCancellations(root: File): List<String> = root.walkTopDown().filter { it.extension == "kt" }.sorted()
            .flatMap { file ->
                val lines = file.readLines()
                val path = file.relativeTo(root).path
                var suspendDepth = -1
                var depth = 0
                var cancellationCaught = false
                lines.mapIndexedNotNull { index, line ->
                    val code = line.substringBefore("//")
                    if (suspendDepth < 0 && Regex("""\bsuspend\s+fun\b""").containsMatchIn(code)) {
                        suspendDepth = depth
                        cancellationCaught = false
                    }
                    if (code.contains("CancellationException)")) cancellationCaught = true
                    val broad = Regex("""catch\s*\(\s*\w+\s*:\s*(Exception|Throwable)\s*\)""").containsMatchIn(code)
                    val found = if (suspendDepth >= 0 && broad && !cancellationCaught) "$path:${index + 1}" else null
                    if (code.trimStart().startsWith("try")) cancellationCaught = false
                    depth += code.count { it == '{' } - code.count { it == '}' }
                    if (suspendDepth >= 0 && depth <= suspendDepth && code.contains("}")) suspendDepth = -1
                    found
                }
            }.toList()
    }
}
