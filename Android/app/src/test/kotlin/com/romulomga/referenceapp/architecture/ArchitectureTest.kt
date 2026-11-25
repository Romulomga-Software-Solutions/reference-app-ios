package com.romulomga.referenceapp.architecture

import io.github.romulomga.corekit.testing.ArchitectureCheck
import io.github.romulomga.corekit.testing.ArchitectureRule
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A arquitetura escrita no `ARQUITETURA.md`, conferida no código: um desvio quebra este teste com o arquivo e a linha,
 * em vez de esperar uma revisão. Gêmeo do `ArchitectureTests` do iOS, com as regras do Android (as da proposta Now in
 * Android: `stateIn`, estado mutável exposto, chave fora da navegação, mock).
 *
 * Toda regra tem a sua violação plantada em [PLANTED], e um teste confere que nenhuma regra fica sem a dela.
 */
class ArchitectureTest {
    @Test
    fun theSourcesFollowTheArchitecture() {
        assertTrue("o caminho das fontes está errado", SOURCES.resolve("app/MainActivity.kt").isFile)

        val found = ArchitectureCheck.violations(SOURCES, rules(), forbiddenFolders = FORBIDDEN_FOLDERS) + spanningViolations(SOURCES) +
            screensWithoutScreenshot(SOURCES, TESTS)

        assertEquals("\n" + found.joinToString("\n"), emptyList<String>(), found)
    }

    @Test
    fun theTestsFollowTheirRules() {
        assertTrue("o caminho dos testes está errado", TESTS.resolve("architecture/ArchitectureTest.kt").isFile)

        val found = ArchitectureCheck.violations(TESTS, TEST_RULES)

        assertEquals("\n" + found.joinToString("\n"), emptyList<String>(), found)
    }

    /** Os filtros não são vazios: um caminho errado ou uma pasta renomeada faria toda regra passar. */
    @Test
    fun theRulesSeeTheCode() {
        val files = kotlinFiles(SOURCES)

        assertTrue(files.count(::isScreen) >= 7)
        assertTrue(files.count(::isViewModel) >= 8)
        assertTrue(files.count(::isNavigation) >= 4)
        assertTrue(files.count { it.startsWith("di/") } >= 3)
        assertTrue(files.count { it.startsWith("data/") } >= 10)
        assertTrue(files.count { it.startsWith("domain/") } >= 4)
        assertTrue(files.count { it.startsWith("designsystem/") } >= 3)
        assertTrue(ArchitectureCheck.entityTypeNames(SOURCES).size >= 4)
        assertTrue(kotlinFiles(TESTS).count { it.endsWith("ScreenScreenshotTest.kt") } >= 7)
    }

    @Test
    fun everyRuleHasItsPlantedViolation() {
        val names = (rules() + TEST_RULES).map { it.name }.toSet()

        assertEquals(names, PLANTED.map { it.rule }.toSet())
    }

    /** Cada violação plantada volta com o nome da regra, no arquivo e na linha onde foi plantada. */
    @Test
    fun eachPlantedViolationIsSeen() {
        val byName = (rules() + TEST_RULES).associateBy { it.name }

        for (planted in PLANTED) {
            val found = check(byName.getValue(planted.rule), mapOf(planted.path to planted.text))

            assertEquals(planted.rule, 1, found.size)
            assertTrue(found.single(), found.single().startsWith("${planted.path}:${planted.line}: ${planted.rule}: "))
        }
    }

    /** As formas permitidas passam: o padrão não pode barrar o próprio padrão. */
    @Test
    fun theAllowedFormsPass() {
        val allowed = mapOf(
            "feature/x/XViewModel.kt" to """
                |@HiltViewModel
                |class XViewModel @Inject constructor(clock: Clock) : ViewModel() {
                |    private val notice = MutableStateFlow<Notice?>(null)
                |    val state: StateFlow<XUiState> = notice.map(::XUiState).stateInScreen(viewModelScope, XUiState())
                |    private val year = LocalDate.now(clock).year
                |}
            """.trimMargin(),
            "feature/x/navigation/XNavigation.kt" to "data object XKey : NavKey\nentry<XKey> { XRoute(viewModel = hiltViewModel()) }",
            "app/TopLevel.kt" to "val tabs: List<NavKey> = listOf(XKey)",
            "di/AppModule.kt" to "@Module\nobject AppModule\nval version = BuildConfig.VERSION_NAME",
            "data/x/XRepository.kt" to "import okhttp3.OkHttpClient"
        )

        val found = check(rules(), allowed)

        assertEquals("\n" + found.joinToString("\n"), emptyList<String>(), found)
    }

    // Regras que atravessam linhas

    @Test
    fun everyScreenHasAViewModel() {
        val found = planting(
            ::screensWithoutViewModel,
            mapOf(
                "feature/x/XScreen.kt" to "@Composable\nfun XScreen(state: XUiState) {}",
                "feature/x/XViewModel.kt" to "class XViewModel",
                "feature/y/YScreen.kt" to "@Composable\nfun YScreen() {}"
            )
        )

        assertEquals(listOf("feature/y/YScreen.kt: screen without a view model"), found)
    }

    @Test
    fun aViewModelNoRouteTakesIsSeen() {
        val found = planting(
            ::viewModelsWithoutRoute,
            mapOf(
                "feature/x/XViewModel.kt" to "class XViewModel @Inject constructor() : ViewModel()",
                "feature/x/XScreen.kt" to "fun XRoute(viewModel: XViewModel) {}",
                "feature/y/YViewModel.kt" to "class YViewModel @Inject constructor() : ViewModel()"
            )
        )

        assertEquals(listOf("feature/y/YViewModel.kt: view model no route or app/ takes"), found)
    }

    @Test
    fun aRetryOutsideAFlightIsSeen() {
        val found = planting(
            ::retriesOutsideAFlight,
            mapOf(
                "feature/x/XViewModel.kt" to """
                        |class XViewModel : ViewModel() {
                        |    private val retrying = SingleFlight()
                        |
                        |    fun retry(): Job? = refresh()
                        |
                        |    fun refresh(): Job? = retrying.launchJob(viewModelScope) { repository.refresh() }
                        |
                        |    fun refreshHeader() {
                        |        viewModelScope.launch { repository.refresh() }
                        |    }
                        |}
                """.trimMargin()
            )
        )

        assertEquals(listOf("feature/x/XViewModel.kt:8: refreshHeader runs outside a SingleFlight"), found)
    }

    @Test
    fun aLoadInsideTheFlowIsSeen() {
        val found = planting(
            ::loadsInsideTheFlow,
            mapOf(
                "feature/x/XViewModel.kt" to """
                        |val state = combine(repository.values { it }, notice) { value, notice ->
                        |    if (value.failed) repository.load(year)
                        |    XUiState(value, notice)
                        |}.onStart { repository.load(year) }.stateInScreen(viewModelScope, XUiState())
                """.trimMargin()
            )
        )

        assertEquals(listOf("feature/x/XViewModel.kt:2: load inside the screen's flow (ask once, in onStart)"), found)
    }

    @Test
    fun anUnregisteredSessionCacheIsSeen() {
        val found = planting(
            ::unregisteredSessionCaches,
            mapOf(
                "data/x/XRepository.kt" to "class XRepository @Inject constructor() : SnapshotCache<XSnapshot> {",
                "data/y/YRepository.kt" to "class YRepository @Inject constructor(\n    api: Api\n) : SessionCache {",
                "di/CacheModule.kt" to "@Binds\n@IntoSet\nfun x(repository: XRepository): SessionCache"
            )
        )

        assertEquals(listOf("data/y/YRepository.kt: session cache not in the SessionCaches set (@Binds @IntoSet in di/)"), found)
    }

    @Test
    fun anActivityWithoutTheAppLocaleIsSeen() {
        val found = planting(
            ::activitiesWithoutAppLocale,
            mapOf(
                "app/XActivity.kt" to "@AndroidEntryPoint\nclass XActivity : ComponentActivity() {\n}",
                "app/YActivity.kt" to "class YActivity : ComponentActivity() {\n" +
                    "    override fun attachBaseContext(newBase: Context) {\n" +
                    "        super.attachBaseContext(newBase)\n        useAppLocale()\n    }\n}",
                "feature/z/ZScreen.kt" to "fun ZScreen() {}"
            )
        )

        assertEquals(listOf("app/XActivity.kt: activity without useAppLocale() in attachBaseContext"), found)
    }

    @Test
    fun aScreenWithoutAScreenshotIsSeen() {
        val found = planting(
            { root -> screensWithoutScreenshot(root.resolve("main"), root.resolve("test"), pending = setOf("ZScreen")) },
            mapOf(
                "main/feature/x/XScreen.kt" to "@Composable\nfun XScreen(state: XUiState) {}",
                "test/feature/x/XScreenScreenshotTest.kt" to "class XScreenScreenshotTest : ScreenshotTest()",
                "main/feature/y/YScreen.kt" to "@Composable\nfun YRoute(viewModel: YViewModel) {}\n\n@Composable\nfun YScreen() {}",
                "main/feature/z/ZScreen.kt" to "@Composable\nfun ZScreen() {}"
            )
        )

        assertEquals(listOf("feature/y/YScreen.kt:5: screen without a screenshot test (YScreenScreenshotTest)"), found)
    }

    /** A lista de pendentes só diminui: uma tela que ganhou captura, ou que sumiu, sai dela. */
    @Test
    fun thePendingScreenshotsAreStillPending() {
        val screens = screenNames(SOURCES)

        for (name in PENDING_SCREENSHOTS) {
            val path = screens[name]

            assertTrue("$name is in PENDING_SCREENSHOTS but no feature/ declares it", path != null)
            assertTrue("$name has its screenshot test: take it out of PENDING_SCREENSHOTS", !hasScreenshotTest(TESTS, path!!, name))
        }
    }

    companion object {
        /** O Gradle roda o teste com o diretório do módulo como atual. */
        val SOURCES = File("src/main/kotlin/com/romulomga/referenceapp")

        val TESTS = File("src/test/kotlin/com/romulomga/referenceapp")

        /** As do iOS, em minúsculas (as pastas do Kotlin), mais as do Homer. */
        private val FORBIDDEN_FOLDERS =
            setOf("views", "viewmodels", "screens", "utils", "helpers", "extensions", "managers", "repositories")

        private const val APP = """com\.romulomga\.referenceapp"""

        private const val CLOCK =
            """\b(Instant|LocalDate|LocalDateTime|LocalTime|ZonedDateTime|OffsetDateTime|Year|YearMonth)\.now\(\)|""" +
                """\bSystem\.currentTimeMillis\(|\bClock\.system(DefaultZone|UTC)?\("""

        fun isScreen(path: String): Boolean = path.startsWith("feature/") && path.endsWith("Screen.kt")

        fun isViewModel(path: String): Boolean = (path.startsWith("feature/") || path.startsWith("app/")) && path.endsWith("ViewModel.kt")

        fun isNavigation(path: String): Boolean = path.startsWith("feature/") && path.contains("/navigation/")

        /** A tela e a ViewModel: o lado que desenha e decide, que recebe valores e pede ao repositório. */
        private fun isScreenSide(path: String): Boolean = isScreen(path) || isViewModel(path)

        /** As regras de linha. A do `@Entity` lê os nomes do código, como a do `@Model` do iOS. */
        fun rules(): List<ArchitectureRule> = RULES + entityRule(ArchitectureCheck.entityTypeNames(SOURCES))

        fun entityRule(names: List<String>): ArchitectureRule = ArchitectureRule(
            "a Room @Entity outside data/",
            files = { !it.startsWith("data/") },
            forbidding = """\b(${names.joinToString("|")})\b"""
        )

        private val RULES = listOf(
            // O domínio só calcula: Kotlin e Java puros, nenhuma camada do app, nenhum relógio.
            ArchitectureRule(
                "domain imports beyond Kotlin and Java",
                files = { it.startsWith("domain/") },
                forbidding = """^import (?!java\.|kotlin\.|kotlinx\.serialization\.)"""
            ),
            ArchitectureRule(
                "domain knows another layer of the app",
                files = { it.startsWith("domain/") },
                forbidding = """\b$APP\.(app|feature|data|core|designsystem|di)\b"""
            ),
            ArchitectureRule(
                "screen, view model or domain reads the clock (the time comes injected)",
                files = { isScreenSide(it) || it.startsWith("domain/") },
                forbidding = CLOCK
            ),
            // A versão e o build chegam do `di/`, o único que lê o `BuildConfig`.
            ArchitectureRule("BuildConfig outside di/", files = { !it.startsWith("di/") }, forbidding = """\bBuildConfig\b"""),
            // Toda ViewModel é montada na navegação (`feature/*/navigation/`) ou na casca (`app/`), nunca na tela.
            ArchitectureRule(
                "view model built outside navigation/ and app/",
                files = { !isNavigation(it) && !it.startsWith("app/") },
                forbidding = """\bhiltViewModel\b|(?<![@\w])[A-Z]\w*ViewModel\s*\("""
            ),
            ArchitectureRule(
                "screen takes a default view model (the navigation hands it)",
                files = { it.startsWith("feature/") },
                forbidding = """\bviewModel\s*:\s*\w+ViewModel\s*="""
            ),
            // A tela e o componente recebem callbacks; quem navega é a entrada da navegação.
            ArchitectureRule(
                "screen or component takes the Navigator",
                files = { (it.startsWith("feature/") && !isNavigation(it)) || it.startsWith("designsystem/") },
                forbidding = """\bNavigator\b"""
            ),
            ArchitectureRule("@Module outside di/", files = { !it.startsWith("di/") }, forbidding = """^@Module\b"""),
            // A casca das abas só desenha o que a `TabBadgesViewModel` conta (decisão 36): não lê repositório nem banco.
            ArchitectureRule(
                "the tab shell reads a repository (the badges are a view model's)",
                files = { it == "app/MainTabs.kt" },
                forbidding = """\b\w+(Repository|Dao)\b"""
            ),
            // As chaves moram na navegação de cada feature; as abas, na casca.
            ArchitectureRule(
                "NavKey declared outside navigation/ and app/",
                files = { !isNavigation(it) && !it.startsWith("app/") },
                forbidding = """[:,]\s*([\w.]+\.)?(NavKey|NavigableKey)\b"""
            ),
            // As camadas de baixo não conhecem as telas: o que uma ponte precisa de uma tela chega pelo `di/`.
            ArchitectureRule(
                "core/, data/ or domain/ knows a feature",
                files = { it.startsWith("core/") || it.startsWith("data/") || it.startsWith("domain/") },
                forbidding = """\b$APP\.(feature|app)\."""
            ),
            ArchitectureRule(
                "designsystem/ knows a feature, data/ or the shell (what it draws comes in as a parameter)",
                files = { it.startsWith("designsystem/") },
                forbidding = """\b$APP\.(feature|data|app|di)\."""
            ),
            ArchitectureRule(
                "data/ imports Compose or DSKit",
                files = { it.startsWith("data/") },
                forbidding = """^import (androidx\.compose|io\.github\.romulomga\.dskit)\."""
            ),
            ArchitectureRule(
                "network imported outside data/, di/ and app/",
                files = { !it.startsWith("data/") && !it.startsWith("di/") && !it.startsWith("app/") },
                forbidding = """^import (okhttp3|io\.github\.romulomga\.corekit\.network)\."""
            ),
            // A tela recebe valores, `Loadable` e `SyncStatus`, e pede ao repositório.
            ArchitectureRule(
                "screen or view model cites the plumbing",
                files = ::isScreenSide,
                forbidding =
                    """\b(SyncEngine|BanksEngine|KeyedResource|PagedResource|SessionCaches|Outbox|SyncOutbox|SyncWork|BrasilApi|""" +
                        """OkHttpClient|AppDatabase|RoomDatabase|\w+Dao)\b"""
            ),
            // O estado de tela é o `stateInScreen` do CoreKit: o `WhileSubscribed(5_000)` do guia, com nome.
            ArchitectureRule("stateIn in a feature (use stateInScreen)", files = {
                it.startsWith("feature/")
            }, forbidding = """\.stateIn\s*\("""),
            ArchitectureRule("SharingStarted.Eagerly or Lazily", files = { true }, forbidding = """\bSharingStarted\.(Eagerly|Lazily)\b"""),
            ArchitectureRule(
                "mutable state exposed by a view model",
                files = ::isViewModel,
                forbidding = """^(?!private\b)((public|internal|protected|override)\s+)*(val|var)\s+\w+\s*""" +
                    """(:\s*|=\s*)Mutable(State|Shared)Flow\b"""
            ),
            ArchitectureRule("GlobalScope or runBlocking", files = { true }, forbidding = """\bGlobalScope\b|\brunBlocking\b"""),
            // A tela sabe de uma mudança pelo fluxo do repositório, nunca por um sinal "mudou" escrito à mão.
            ArchitectureRule("manual change signal outside core/", files = {
                !it.startsWith("core/")
            }, forbidding = """\bMutableSharedFlow\b"""),
            // A carga idempotente vai no `onStart` do fluxo da ViewModel; nada de carga num efeito da tela.
            ArchitectureRule(
                "screen loads in an effect",
                files = ::isScreen,
                forbidding = """\bLaunchedOnce\b|\bLaunchedEffect\(.*\)\s*\{\s*viewModel\.(load|refresh|sync)\w*\("""
            ),
            ArchitectureRule("Toast in a feature (the view model sends a Notice)", files = {
                it.startsWith("feature/")
            }, forbidding = """\bToast\.makeText\("""),
            ArchitectureRule("launch options read outside di/", files = {
                !it.startsWith("di/")
            }, forbidding = """\.get(Boolean|String|Int|Long)Extra\("""),
            ArchitectureRule(
                "the user's identity goes to the crash reporter or telemetry",
                files = { true },
                forbidding = """\bsetUserId\(|\bsetUserID\(|"enduser\."""
            ),
            ArchitectureRule(
                "SharedPreferences outside core/ and di/",
                files = { !it.startsWith("core/") && !it.startsWith("di/") },
                forbidding = """\bSharedPreferences\b|\bgetSharedPreferences\("""
            ),
            // Texto de produto mora no `strings.xml`; a tela lê por `stringResource`.
            ArchitectureRule(
                "literal text in a screen (use strings.xml)",
                files = { it.startsWith("feature/") || it.startsWith("designsystem/") || it.startsWith("app/") },
                forbidding = """\bText\(\s*"|\b(title|message|label|text|headline|supporting|contentDescription)\s*=\s*"[^"]*\p{L}"""
            ),
            ArchitectureRule(
                "product text glued together (one string resource with arguments)",
                files = { true },
                forbidding = """\b(stringResource|getString)\((?:[^()]|\([^()]*\))*\)\s*\+|\+\s*(stringResource|getString)\("""
            ),
            ArchitectureRule(
                "plural by hand (use plurals)",
                files = { true },
                forbidding = """\b(count|size)\s*==\s*1\b.*\b(stringResource|R\.string)\b"""
            ),
            ArchitectureRule("empty catch", files = { true }, forbidding = """\bcatch\s*\([^)]*\)\s*\{\s*\}"""),
            ArchitectureRule(
                "designsystem/ calls a service of the system (core/)",
                files = { it.startsWith("designsystem/") },
                forbidding = """\bgetSystemService\b|\bcontentResolver\b|\bNotificationManager\b|\bLocationManager\b"""
            ),
            ArchitectureRule(
                "component takes a view model",
                files = { it.startsWith("designsystem/") },
                forbidding = """\bhiltViewModel\(|:\s*\w*ViewModel\b"""
            ),
            ArchitectureRule(
                "components/ folder inside a feature (a part of one screen is private in its file)",
                files = { it.startsWith("feature/") && it.contains("/components/") },
                forbidding = """^package\b"""
            ),
            // Os estados de exemplo vão ao release com a tela: foto de exemplo é recurso local, nunca a rede.
            ArchitectureRule(
                "sample data points at the network",
                files = { it.startsWith("feature/") || it.startsWith("designsystem/") },
                forbidding = """"https?://"""
            )
        )

        /** As regras dos testes: dublê à mão, nunca biblioteca de mock; espera pela condição, nunca por tempo. */
        val TEST_RULES = listOf(
            ArchitectureRule(
                "mock library in a test (write a double in support/)",
                files = { !it.startsWith("architecture/") },
                forbidding = """^import (io\.mockk|org\.mockito|com\.nhaarman\.mockitokotlin2?)\b"""
            ),
            ArchitectureRule(
                "test sleeps (wait for the condition or move the virtual clock)",
                files = { !it.startsWith("architecture/") },
                forbidding = """\bThread\.sleep\(|\bSystemClock\.sleep\("""
            ),
            ArchitectureRule(
                "screenshot test extends DSScreenshotTest (extend AppScreenshotTest, which keeps the app's language)",
                files = { !it.startsWith("architecture/") && it != "designsystem/AppScreenshotTest.kt" },
                forbidding = """:\s*DSScreenshotTest\(\)"""
            )
        )

        data class Planted(val rule: String, val path: String, val text: String, val line: Int = 1)

        /** Uma violação por regra, com o arquivo onde ela não pode estar. */
        val PLANTED = listOf(
            Planted("a Room @Entity outside data/", "feature/x/XScreen.kt", "val record: ItemRecord"),
            Planted("domain imports beyond Kotlin and Java", "domain/x/X.kt", "import android.util.Log"),
            Planted(
                "domain knows another layer of the app",
                "domain/x/X.kt",
                "val x = com.romulomga.referenceapp.data.items.ItemDao::class"
            ),
            Planted(
                "screen, view model or domain reads the clock (the time comes injected)",
                "feature/x/XViewModel.kt",
                "val year = LocalDate.now().year"
            ),
            Planted("BuildConfig outside di/", "feature/x/XViewModel.kt", "val version = BuildConfig.VERSION_NAME"),
            Planted("view model built outside navigation/ and app/", "feature/x/XScreen.kt", "val viewModel: XViewModel = hiltViewModel()"),
            Planted(
                "screen takes a default view model (the navigation hands it)",
                "feature/x/XScreen.kt",
                "fun XRoute(viewModel: XViewModel = remember { x })"
            ),
            Planted("screen or component takes the Navigator", "feature/x/XScreen.kt", "fun XScreen(navigator: Navigator) {}"),
            Planted("@Module outside di/", "data/x/XModule.kt", "@Module"),
            Planted(
                "the tab shell reads a repository (the badges are a view model's)",
                "app/MainTabs.kt",
                "fun MainTabs(items: ItemsRepository) {}"
            ),
            Planted("NavKey declared outside navigation/ and app/", "feature/x/x/XScreen.kt", "data object XKey : NavKey"),
            Planted(
                "NavKey declared outside navigation/ and app/",
                "feature/x/x/XScreen.kt",
                "data object YKey : androidx.navigation3.runtime.NavKey"
            ),
            Planted(
                "NavKey declared outside navigation/ and app/",
                "feature/x/x/XScreen.kt",
                "data class ZKey(val id: String) : NavigableKey"
            ),
            Planted(
                "core/, data/ or domain/ knows a feature",
                "core/x/X.kt",
                "import com.romulomga.referenceapp.feature.items.list.ItemListScreen"
            ),
            Planted(
                "designsystem/ knows a feature, data/ or the shell (what it draws comes in as a parameter)",
                "designsystem/XCard.kt",
                "import com.romulomga.referenceapp.data.items.ItemsRepository"
            ),
            Planted("data/ imports Compose or DSKit", "data/x/X.kt", "import androidx.compose.runtime.Composable"),
            Planted("network imported outside data/, di/ and app/", "feature/x/XViewModel.kt", "import okhttp3.OkHttpClient"),
            Planted(
                "screen or view model cites the plumbing",
                "feature/x/XViewModel.kt",
                "class XViewModel(private val engine: BanksEngine)"
            ),
            Planted(
                "stateIn in a feature (use stateInScreen)",
                "feature/x/XViewModel.kt",
                "val state = flow.stateIn(viewModelScope, SharingStarted.Lazily, X)"
            ),
            Planted(
                "SharingStarted.Eagerly or Lazily",
                "data/x/XRepository.kt",
                "val shared = flow.shareIn(scope, SharingStarted.Eagerly)"
            ),
            Planted("mutable state exposed by a view model", "feature/x/XViewModel.kt", "    val state = MutableStateFlow(0)"),
            Planted("GlobalScope or runBlocking", "data/x/X.kt", "runBlocking { load() }"),
            Planted("manual change signal outside core/", "data/x/XChanges.kt", "private val changes = MutableSharedFlow<Unit>()"),
            Planted("screen loads in an effect", "feature/x/XScreen.kt", "LaunchedEffect(Unit) { viewModel.load() }"),
            Planted(
                "Toast in a feature (the view model sends a Notice)",
                "feature/x/XScreen.kt",
                "Toast.makeText(context, text, Toast.LENGTH_SHORT).show()"
            ),
            Planted("launch options read outside di/", "app/MainActivity.kt", "val seed = intent.getBooleanExtra(\"seed\", false)"),
            Planted("the user's identity goes to the crash reporter or telemetry", "core/x/X.kt", "analytics.setUserId(user.id)"),
            Planted("SharedPreferences outside core/ and di/", "data/x/X.kt", "context.getSharedPreferences(\"x\", 0)"),
            Planted("literal text in a screen (use strings.xml)", "feature/x/XScreen.kt", "Text(\"Nenhum item\")"),
            Planted(
                "product text glued together (one string resource with arguments)",
                "feature/x/XScreen.kt",
                "val t = stringResource(R.string.x) + name"
            ),
            Planted("plural by hand (use plurals)", "feature/x/XScreen.kt", "if (count == 1) stringResource(R.string.one_item) else other"),
            Planted("empty catch", "data/x/X.kt", "try { load() } catch (error: Exception) { }"),
            Planted(
                "designsystem/ calls a service of the system (core/)",
                "designsystem/X.kt",
                "context.getSystemService(LocationManager::class.java)"
            ),
            Planted("component takes a view model", "designsystem/XCard.kt", "fun XCard(viewModel: XViewModel) {}"),
            Planted(
                "components/ folder inside a feature (a part of one screen is private in its file)",
                "feature/x/components/XRow.kt",
                "package x"
            ),
            Planted("sample data points at the network", "feature/x/XScreen.kt", "val photo = \"https://example.com/a.jpg\""),
            Planted("mock library in a test (write a double in support/)", "feature/x/XViewModelTest.kt", "import io.mockk.mockk"),
            Planted("test sleeps (wait for the condition or move the virtual clock)", "data/XTest.kt", "Thread.sleep(300)"),
            Planted(
                "screenshot test extends DSScreenshotTest (extend AppScreenshotTest, which keeps the app's language)",
                "feature/x/XScreenScreenshotTest.kt",
                "class XScreenScreenshotTest : DSScreenshotTest() {"
            )
        )

        /**
         * As telas que ainda não têm `XScreenScreenshotTest`. Só diminui (o `thePendingScreenshotsAreStillPending`
         * confere): tela nova nasce com a captura.
         */
        val PENDING_SCREENSHOTS: Set<String> = emptySet()

        // As regras que atravessam linhas, cada uma com a sua violação plantada acima.

        private val SCREEN_FUNCTION = Regex("""^(?:internal\s+)?fun (\w+Screen)\(""")

        /** Toda `fun XScreen(` de `feature/` → o arquivo onde mora e a linha. */
        private fun screenDeclarations(sources: File): List<Triple<String, String, Int>> = kotlinFiles(sources)
            .filter { it.startsWith("feature/") }
            .flatMap { path ->
                sources.resolve(path).readLines().withIndex().mapNotNull { (index, line) ->
                    SCREEN_FUNCTION.find(line)?.let { Triple(it.groupValues[1], path, index + 1) }
                }
            }

        private fun screenNames(sources: File): Map<String, String> = screenDeclarations(sources).associate { (name, path) -> name to path }

        /** O espelho: `feature/items/list/ItemListScreen.kt` → `feature/items/list/ItemListScreenScreenshotTest.kt` nos testes. */
        private fun hasScreenshotTest(tests: File, screenPath: String, name: String): Boolean =
            tests.resolve(screenPath.substringBeforeLast('/') + "/${name}ScreenshotTest.kt").isFile

        /** Toda tela de `feature/` tem captura (claro, escuro, fonte a 200 %, com o ATF), ou está em [PENDING_SCREENSHOTS]. */
        fun screensWithoutScreenshot(sources: File, tests: File, pending: Set<String> = PENDING_SCREENSHOTS): List<String> =
            screenDeclarations(sources)
                .filter { (name, path) -> name !in pending && !hasScreenshotTest(tests, path, name) }
                .map { (name, path, line) -> "$path:$line: screen without a screenshot test (${name}ScreenshotTest)" }

        fun spanningViolations(root: File): List<String> =
            screensWithoutViewModel(root) + viewModelsWithoutRoute(root) + retriesOutsideAFlight(root) + loadsInsideTheFlow(root) +
                unregisteredSessionCaches(root) + activitiesWithoutAppLocale(root)

        /** Toda tela tem ViewModel: `feature/**/XScreen.kt` tem `XViewModel.kt` na mesma pasta. */
        fun screensWithoutViewModel(root: File): List<String> = kotlinFiles(root)
            .filter(::isScreen)
            .filterNot { path -> root.resolve(path.removeSuffix("Screen.kt") + "ViewModel.kt").isFile }
            .map { "$it: screen without a view model" }

        /** Toda ViewModel chega à tela pela navegação: uma `XRoute(viewModel: X…)` a recebe, ou a casca (`app/`) a usa. */
        fun viewModelsWithoutRoute(root: File): List<String> {
            val texts = kotlinFiles(root).associateWith { root.resolve(it).readText() }

            return texts.filterKeys(::isViewModel).mapNotNull { (path, text) ->
                val name = Regex("""class (\w+ViewModel)\b""").find(text)?.groupValues?.get(1) ?: return@mapNotNull null
                val taken = texts.any { (other, body) ->
                    Regex("""fun \w+Route\(\s*viewModel:\s*$name\b""").containsMatchIn(body) ||
                        (other.startsWith("app/") && Regex("""\b$name\b""").containsMatchIn(body))
                }

                if (taken) null else "$path: view model no route or app/ takes"
            }.sorted()
        }

        /**
         * Todo `retry…()`/`refresh…()` de ViewModel roda num `SingleFlight` ou entrega a um que roda: o puxar e o botão
         * dividem a trava. Lê a função inteira.
         */
        fun retriesOutsideAFlight(root: File): List<String> = kotlinFiles(root).filter(::isViewModel).flatMap { path ->
            val lines = root.resolve(path).readLines()
            val flights = lines.mapNotNull { Regex("""val (\w+) = (Keyed)?SingleFlight""").find(it)?.groupValues?.get(1) }
            val runsInAFlight =
                Regex("""\b(${flights.joinToString("|").ifEmpty { "-" }})\.(launch|launchJob|run)\b|(?<![.\w])(retry|refresh)\w*\(\)""")

            lines.withIndex().mapNotNull { (index, line) ->
                val name = Regex("""^\s*fun ((retry|refresh)\w*)\(""").find(line)?.groupValues?.get(1) ?: return@mapNotNull null
                val body = (
                    listOf(line.substringAfter("$name(").substringAfter(")")) +
                        lines.drop(index + 1).takeWhile { !it.trimStart().startsWith("fun ") }
                    )
                    .joinToString("\n")

                if (runsInAFlight.containsMatchIn(body)) null else "$path:${index + 1}: $name runs outside a SingleFlight"
            }
        }

        /**
         * A carga se pede uma vez, antes do fluxo (`onStart`), nunca a cada valor: a falha vira um valor que pede de novo,
         * e a tela aberta pergunta ao servidor sem parar. Lê o estado da ViewModel, do `val state` ao `stateInScreen`.
         */
        fun loadsInsideTheFlow(root: File): List<String> = kotlinFiles(root).filter(::isViewModel).flatMap { path ->
            val lines = root.resolve(path).readLines()
            val found = mutableListOf<String>()
            var inState = false

            lines.forEachIndexed { index, line ->
                if (Regex("""\bval state\b""").containsMatchIn(line)) inState = true

                val asks = Regex("""\.(load\w*|syncIfStale|refresh\w*)\(""").containsMatchIn(line)

                if (inState && asks &&
                    !line.contains("onStart")
                ) {
                    found += "$path:${index + 1}: load inside the screen's flow (ask once, in onStart)"
                }

                if (line.contains("stateInScreen(")) inState = false
            }

            found
        }

        /** Todo cache de sessão de `data/` entra no conjunto do `SessionCaches` (um `@Binds @IntoSet` em `di/`). */
        fun unregisteredSessionCaches(root: File): List<String> {
            val files = kotlinFiles(root)
            val di = files.filter { it.startsWith("di/") }.joinToString("\n") { root.resolve(it).readText() }

            return files.filter { it.startsWith("data/") }.mapNotNull { path ->
                val text = root.resolve(path).readText()
                val name = Regex("""class (\w+)[^{]*?:\s*(SessionCache|SnapshotCache<)""").find(text)?.groupValues?.get(1)
                    ?: return@mapNotNull null

                if (Regex("""@IntoSet\s+fun \w+\(\w+: $name\)""").containsMatchIn(di)) {
                    null
                } else {
                    "$path: session cache not in the SessionCaches set (@Binds @IntoSet in di/)"
                }
            }.sorted()
        }

        /**
         * Toda `Activity` fixa a língua em pt-BR no `attachBaseContext` (`useAppLocale`): sem isso, num aparelho fora do
         * português, os textos do DSKit e do Material 3 saem em inglês.
         */
        fun activitiesWithoutAppLocale(root: File): List<String> = kotlinFiles(root).filter { path ->
            val lines = root.resolve(path).readLines()

            lines.any { Regex("""\bclass\s+\w+\s*:\s*\w*Activity\(\)""").containsMatchIn(it) } &&
                lines.none { it.substringBefore("//").contains("useAppLocale()") }
        }.map { "$it: activity without useAppLocale() in attachBaseContext" }

        fun kotlinFiles(root: File): List<String> = root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .map { it.relativeTo(root).invariantSeparatorsPath }
            .sorted()
            .toList()

        /** Os arquivos [planted] (caminho → texto) num diretório temporário; quem chama o apaga. */
        fun plant(planted: Map<String, String>): File {
            val root = Files.createTempDirectory("ArchitectureTestProbe").toFile()

            planted.forEach { (path, text) -> root.resolve(path).apply { parentFile.mkdirs() }.writeText(text) }

            return root
        }

        /** O que [rule] acha nos arquivos [planted], com o diretório apagado no fim. */
        fun planting(rule: (File) -> List<String>, planted: Map<String, String>): List<String> {
            val root = plant(planted)

            try {
                return rule(root)
            } finally {
                root.deleteRecursively()
            }
        }

        fun check(rule: ArchitectureRule, planted: Map<String, String>): List<String> = check(listOf(rule), planted)

        fun check(rules: List<ArchitectureRule>, planted: Map<String, String>): List<String> {
            val root = plant(planted)

            try {
                return ArchitectureCheck.violations(root, rules)
            } finally {
                root.deleteRecursively()
            }
        }
    }
}
