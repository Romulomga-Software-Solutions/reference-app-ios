# Reference App

App de exemplo do padrão.

- **Arquitetura: [`ARQUITETURA.md`](ARQUITETURA.md)** (camadas, pastas, DI, navegação, dados, testes, onde pôr uma
  coisa nova). É a fonte do padrão: o `CLAUDE.md` global aponta para cá.
  Mudou a organização ou uma regra, atualize lá, no `DECISOES.md` e no teste de arquitetura. Este arquivo fica só com o que é deste projeto.
- **Gêmeos (dono, 27/11):** uma sessão trabalha só em `iOS/` ou só em `Android/`, e a tarefa que vale para o outro lado
  termina com o "Prompt para o gêmeo" (regra global). O `ARQUITETURA.md`, o `DECISOES.md` e este arquivo, na raiz, são
  comuns: a sessão que muda uma regra muda o texto deles, e o prompt leva a implementação do outro lado. Vale até o
  repositório se dividir em dois.
- Esqueleto gerado pela skill `novo-app-ios` em 2026-11-17. Bundle ID `com.romulomga.referenceapp`, time `385J8EY5CD`.

## Onde está cada regra

- **Esta página:** o que é do projeto (decisões, flags, armadilhas, comandos).
- **`.claude/rules/ios/` e `.claude/rules/android/`:** um assunto por arquivo (telas, viewmodels, dados, domínio,
  composição, navegação, serviços, design system, textos, testes, projeto), carregado sozinho quando você lê ou edita
  um arquivo do escopo dele. Cada um destila uma seção do `ARQUITETURA.md` e diz qual.
- **`ARQUITETURA.md`:** o desenho com o porquê; **`DECISOES.md`:** cada decisão do padrão.
- **Feature de referência:** Feriados (`iOS/App/Sources/Features/Holidays/`, `Android/…/feature/holidays/`) para
  leitura; o editor de Itens (`Features/Items/ItemEditor/`) para formulário e gravação.

## Verificação automática

| Quando | O que roda |
|---|---|
| Antes de gravar um `.swift` ou `.kt` | Hook (`.claude/hooks/pre_edit.py`): as regras de texto baratas sobre o conteúdo proposto (as `custom_rules` do SwiftLint; o `Android/architecture/src/test/resources/text-rules.tsv`). Bloqueia o que é novo. |
| Depois de gravar | Hook: SwiftLint `--strict` com a baseline no arquivo (e `xcodegen` num `.swift` novo), ou ktlint no `.kt`. |
| Ao encerrar a tarefa | Hook (`stop_check.py`): as regras de arquitetura da plataforma que mudou (`swift test --package-path iOS/Tools/ArchitectureRules`, `./gradlew :architecture:test`, os dois sem compilar o app) e o lint dos arquivos mudados, commitados incluídos. Libera na terceira tentativa, com aviso. Avisa, sem bloquear, quando a tarefa tira um teste ou uma asserção, ou pula um teste. |
| Antes de dar por pronto | As suítes inteiras (ver Comandos). |

As permissões do `.claude/settings.json` barram editar o projeto gerado, os submódulos, os segredos e o `build/`, e
perguntam antes de mexer no `project.yml`, nos entitlements, no lint, no `build-logic/`, no catálogo e no fastlane.

## Decisões da entrevista (2026-11-17)

<!-- Preencha com as respostas da entrevista: plataforma e versão mínima, aparelhos, público e idiomas, o que copiar da
base e o que muda, arquitetura e bibliotecas, monetização, backend e dados, permissões e segundo plano, distribuição,
o que fica fora da v1. -->

## Esqueleto Android: decisões da entrevista (2026-11-25)

- **Escopo:** gêmeo completo do esqueleto iOS, em `Android/`: Itens offline (Room), Feriados online, Bancos meio a meio
  (sync do CoreKit-Android com WorkManager), Ajustes com a chave de estatísticas, tela de recuperação do banco e
  analytics pelo CoreKit-Android com Firebase de exemplo.
- **minSdk 30**, o do CoreKit-Android (o dono preferiu não mexer na lib, 25/11; a entrevista tinha dito 26).
- **Módulos:** `:app` com pacotes (`app/`, `feature/`, `domain/`, `data/`, `designsystem/`, `core/`, `di/`) e o
  `:benchmarks` à parte. Módulos por feature só com gatilho medido (proposta NiA, item 14).
- **Itens da proposta Now in Android que nascem no esqueleto:** 1 (convention plugins em `build-logic/`, por app),
  2 (catálogo de versões), 3 (Roborazzi), 4 (baseline profile e `:benchmarks`), 5 (dublês à mão, sem mock),
  6 (estado de tela por `stateInScreen`), 7 (`Navigator` do CoreKit-Android), 8 (Hilt pelo plugin), 9 (Android Lint
  com avisos como erro). **Sem CI por enquanto** (o dono ainda não tem): as tarefas rodam locais.
- CoreKit-Android e DSKit-Android entram como submódulos numa tag, por `includeBuild`, como no Homer.

## Flags de debug do Android (lidas só em `Android/app/src/main/kotlin/…/di/LaunchOptions.kt`)

Extras da intent de abertura, ignorados fora do debug:
`adb shell am start -n com.romulomga.referenceapp/.app.MainActivity --ez <flag> true`.

- `seed`: dados fictícios num banco vazio.
- `forceDegradedStore`: a tela de recuperação do banco.
- `slowStoreOpen`: o banco leva 3 s para abrir, para ver "Preparando seus dados…".
- `offline`: o app não vê rede (Feriados mostra o erro; Bancos, a cópia guardada).

## Flags de launch (Debug, lidas só em `App/DependencyContainer/DependencyContainer+Launch.swift`)

- `--uitests`: container de preview (banco em memória, ajustes limpos, sem analytics).
- `--seed`: dados fictícios (`seedSamples()` em `App/DependencyContainer/DependencyContainer+Preview.swift`).
- `--force-degraded-store`: a tela de recuperação do banco.
- `--slow-store-open`: o banco leva 3 s para abrir, para ver a tela "Preparando seus dados…".
- `--offline`: o app não vê rede (o simulador não tem modo avião pela linha de comando). Feriados mostra o erro, Bancos
  mostra a cópia guardada ou, na primeira abertura, "Conecte-se à internet para baixar a lista".
- `--analytics-debug`: lida pela política de coleta do CoreKit (`CollectionPolicy.storeBuildsOnly`), não pelo app; liga
  a coleta num build de debug. É a única flag que o app não lê no `+Launch`: a regra "só o `+Launch` lê `ProcessInfo`"
  vale para o código do app, não para o processo.
- Hospedando os testes de unidade, o app sobe no container de preview, sem abrir o banco do simulador nem o Firebase.

## Armadilhas

- **XcodeGen:** edite o `iOS/App/project.yml`, nunca o `.pbxproj`; criou, moveu ou apagou arquivo, rode
  `xcodegen generate` em `iOS/App`. Esvaziou uma pasta (moveu ou apagou o último arquivo), apague a pasta antes de
  gerar: o Finder deixa um `.DS_Store` nela, e o XcodeGen cria um grupo vazio para ela no projeto.
- **Banco versionado (a versão atual é a do `CurrentSchema`):** cada versão carrega a própria cópia dos modelos.
  Mudança num `@Model` depois de publicado: copie os modelos da versão atual para uma nova (`SchemaV<n+1>`), acrescente
  o estágio no `MigrationPlan`, aponte `CurrentSchema` e os `typealias` para ela e tenha no `MigrationTests` um teste
  que abre o banco da versão anterior em disco. Editar a versão publicada no lugar faz o estágio não migrar nada, e o
  banco instalado não abre. Antes da primeira publicação, mude a versão atual no lugar. O `StoreFactory` abre pelo CoreKitPersistence: banco que não abre mostra a tela de
  recuperação e nunca é apagado.
- **Segundo plano:** o id `com.romulomga.referenceapp.sync` está no `BGTaskSchedulerPermittedIdentifiers` do
  `project.yml`. Registrar um id que não está lá derruba o app; o `BackgroundSync` do CoreKit confere e, sem as chaves,
  só avisa no log. Trocou o id, troque nos dois lugares.
- **Cancelamento não é falha:** o `mapError` de todo repositório e motor é o `ServerFailure.map`, que devolve `nil` para
  `CancellationError`, `URLError.cancelled` e `NetworkClientError.requestCancelled`. Um `mapError` que esquece um deles
  mostra erro quando o usuário só saiu da tela.
- **Rede nos testes e previews:** nada sai para a internet fora do app de verdade. Previews, `--uitests` e o app que
  hospeda os testes usam o `SampleNetwork`; os testes, o `NetworkServingMock`. Teste que bate na BrasilAPI de verdade
  fica instável e não entra.
- **Nome do `@Model`:** é o nome da entidade no banco. No esqueleto, `ItemRecord` (o domínio é `Item`); num app já
  publicado, nunca renomeie a classe sem migração.
- **Leitura no fluxo sem a ViewModel:** a leitura passada a `store.values` captura só o store (`{ [store] in store.items() }`), para
  a ViewModel ir embora quando a tela sai.
- **Abertura do banco:** quem abre é o `AppLauncher`, uma vez por processo e fora da thread principal (o SwiftData trava
  com dois containers para os mesmos modelos). O que precisa acontecer antes de o app terminar de abrir fica síncrono
  no `start`: o analytics (um crash na migração tem de chegar ao Crashlytics) e o `BackgroundSync.register` (o sistema
  recusa um registro tardio); a rodada do segundo plano espera o container. Um deep link que chega durante a abertura
  espera as abas (`hold`/`takeHeldURL`).
- **`for await` com closure final não compila:** `for await x in store.values(of: .items) { … } {` confunde o parser;
  passe a leitura entre parênteses, `store.values(of: .items, { [store] in store.items() })`.
- **Tipo novo lido por uma tela:** entra no `StoreSubject` do assunto, senão a tela não vê as gravações dele. O teste
  do assunto no `ReferenceAppStoreTests` grava cada tipo listado e confere (decisão 29).
- **Título da barra:** fica no nível de fora da tela (`.navigationTitle(...)` no body, não dentro de um `if`), senão o
  título grande nasce pequeno.
- **Firebase:** só liga com `iOS/App/Resources/GoogleService-Info.plist` (fora do git), que o dono baixa do console;
  sem ele, o motor do CoreKit fica desligado, o app roda normal e o Release pula o envio dos dSYMs com um aviso. O app não depende do pacote do Firebase direto: só
  do `CoreKitFirebase`.
- **Prova de regra do teste de arquitetura:** plante a violação num arquivo, rode `swift test --package-path
  iOS/Tools/ArchitectureRules` (ou `./gradlew :architecture:test`) e desfaça; confira que o arquivo plantado voltou ao
  original antes de commitar (um `git checkout` encadeado já desfez edição não commitada, e não desfaz arquivo novo).
- **Harmonize em paralelo trava:** as suítes que usam o Harmonize sobre o disco são `@Suite(.serialized)` (o cache de
  arquivos dele roda em `concurrentPerform`); um teste novo dele entra numa dessas suítes.
- **String Catalog:** o `xcodebuild` da linha de comando não grava no `Localizable.xcstrings`; compile no Xcode (ou use
  o `StringCatalogEdit` do MCP do Xcode) e commite o arquivo.
- **Cor do app:** o asset é `Accent` (não `AccentColor`); o `.tint` vem do `.dsTheme(.default)` na raiz.
- **Publicação:** fastlane (`fastlane/`), com a chave da App Store Connect em `fastlane/.env` (fora do git). Lanes:
  `status` e `groups` (só leitura), `build` (build = último do TestFlight + 1), `upload`, `beta` (build + upload) e
  `release` (liga o build à versão e manda para revisão). Antes de `upload`, `beta` ou `release`, confirmar com o dono.

- **Android, capturas:** grave e confira no Mac (`recordRoborazziDebug`/`verifyRoborazziDebug`); o Linux desenha a
  fonte diferente e todas as imagens mudariam. O `org.gradle.caching` está ligado: um `verify` que volta "FROM-CACHE"
  rodou com as mesmas entradas, não é sinal de que pulou a comparação.
- **Android, variantes do baseline profile:** `nonMinifiedRelease` e `benchmarkRelease` têm o pacote
  `com.romulomga.referenceapp.benchmark` (o convention plugin põe o sufixo no `finalizeDsl`, depois do plugin do
  androidx criar os tipos copiando o release). Com o `google-services.json` em `Android/app/`, o plugin do Google deve
  falhar nessas variantes até o pacote `.benchmark` entrar no projeto do Firebase (não conferido: o esqueleto roda sem
  o arquivo). Aparelho de teste: instale só os
  pacotes `com.romulomga.referenceapp*` e desinstale no fim.
- **Android, perfil:** o `baseline-prof.txt` do git é o que vai à loja (`automaticGenerationDuringBuild = false`).
  Mudou uma aba ou a abertura: regenere no aparelho e commite o arquivo; o `BuildFilesTest` falha se uma aba ficar
  sem gerador.

## Comandos

```sh
swift test --package-path iOS/Tools/ArchitectureRules   # as regras de arquitetura do iOS, em segundos
swiftlint lint --strict --baseline .swiftlint.baseline.json
cd iOS/App && xcodegen generate
xcodebuild -project ReferenceApp.xcodeproj -scheme ReferenceApp -destination 'platform=iOS Simulator,id=<UUID>' test
xcodebuild -project ReferenceApp.xcodeproj -scheme ReferenceAppUITests -destination 'platform=iOS Simulator,id=<UUID>' test

# Android (JDK 21; `git submodule update --init` uma vez)
cd Android
./gradlew :build-logic:convention:check ktlint :architecture:test :app:lintDebug :app:testDebugUnitTest :app:verifyRoborazziDebug \
  :app:assembleRelease :benchmarks:assemble
./gradlew :app:recordRoborazziDebug
ANDROID_SERIAL=<serial> ./gradlew :app:generateReleaseBaselineProfile
ANDROID_SERIAL=<serial> ./gradlew :benchmarks:connectedBenchmarkReleaseAndroidTest
```
