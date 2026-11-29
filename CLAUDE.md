# Reference App (iOS)

App de exemplo do padrão, iOS.

- **Arquitetura: [`ARQUITETURA.md`](ARQUITETURA.md)** (camadas, pastas, DI, navegação, dados, testes, onde pôr uma
  coisa nova). É a fonte do padrão: o `CLAUDE.md` global aponta para cá. Mudou a organização ou uma regra, atualize
  lá, no `DECISOES.md` e no teste de arquitetura. Este arquivo fica só com o que é deste projeto.
- **Gêmeo:** `~/Desktop/reference-app-android` (`github.com/Romulomga/reference-app-android`). Uma sessão mexe só neste repositório; a tarefa que
  vale também para o outro lado termina com o "Prompt para o gêmeo" (regra global). O `ARQUITETURA.md` e o
  `DECISOES.md` são o mesmo texto nos dois: quando mudam aqui, o texto novo vai no prompt (o hook do fim avisa).
- Esqueleto gerado pela skill `novo-app-ios` em 2026-11-17; dividido em dois repositórios em 2026-11-27 (decisão 46).
  Bundle ID / pacote `com.romulomga.referenceapp`, time `385J8EY5CD`.

## Onde está cada regra

- **Esta página:** o que é do projeto (decisões, flags, armadilhas, comandos).
- **`.claude/rules/`:** um assunto por arquivo (telas, viewmodels, dados, domínio, composição, navegação, serviços,
  design system, textos, testes, projeto), carregado sozinho quando você lê ou edita um arquivo do escopo dele. Cada
  um destila uma seção do `ARQUITETURA.md` e diz qual.
- **`ARQUITETURA.md`:** o desenho com o porquê; **`DECISOES.md`:** cada decisão do padrão.
- **Feature de referência:** Feriados (`App/Sources/Features/Holidays/`) para leitura; o editor de Itens
  (`Features/Items/ItemEditor/`) para formulário e gravação.

## Verificação automática

| Quando | O que roda |
|---|---|
| Antes de gravar um `.swift` | Hook (`.claude/hooks/pre_edit.py`): as `custom_rules` do SwiftLint sobre o conteúdo proposto. Bloqueia o que é novo. |
| Depois de gravar | Hook: SwiftLint `--strict` com a baseline no arquivo (e `xcodegen` num `.swift` novo). |
| Ao encerrar a tarefa | Hook (`stop_check.py`): `swift test --package-path Tools/ArchitectureRules` (sem compilar o app) e o lint dos arquivos mudados, commitados incluídos. Libera na terceira tentativa, com aviso. Avisa, sem bloquear, quando a tarefa tira um teste ou uma asserção, pula um teste, ou deixa o `ARQUITETURA.md` ou o `DECISOES.md` diferente do Android. |
| Em todo PR | GitHub Actions no runner self-hosted (`.github/workflows/ci.yml`): regras de arquitetura, SwiftLint e testes de unidade. Pelo botão, o "Pesado" (`heavy.yml`): testes de UI e a mutação nos mudados. Sem CD: o fastlane continua à mão (decisão 50). |
| Antes de dar por pronto | As suítes inteiras (ver Comandos) e `Scripts/mutation.sh` nos arquivos mudados (mutação numa cópia, à mão; ver `testes.md` e a skill `testes-primeiro`). |

As permissões do `.claude/settings.json` barram editar o projeto gerado e os segredos, e perguntam antes de mexer no
`project.yml`, nos entitlements, no lint, nas regras de arquitetura e no fastlane.

## Decisões da entrevista (2026-11-17)

<!-- Preencha com as respostas da entrevista: plataforma e versão mínima, aparelhos, público e idiomas, o que copiar da
base e o que muda, arquitetura e bibliotecas, monetização, backend e dados, permissões e segundo plano, distribuição,
o que fica fora da v1. -->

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

- **XcodeGen:** edite o `App/project.yml`, nunca o `.pbxproj`; criou, moveu ou apagou arquivo, rode
  `xcodegen generate` em `App`. O `.xcodeproj` fica fora do git (decisão 51): depois de clonar ou trocar de branch,
  gere antes de abrir o Xcode. Só o `Package.resolved` dele é versionado; mudou a versão de um pacote no
  `project.yml`, abra o projeto (ou `xcodebuild -resolvePackageDependencies`) e commite o `Package.resolved`, senão
  o CI falha. Esvaziou uma pasta (moveu ou apagou o último arquivo), apague a pasta antes de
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
- **Firebase:** só liga com `App/Resources/GoogleService-Info.plist` (fora do git), que o dono baixa do console;
  sem ele, o motor do CoreKit fica desligado, o app roda normal e o Release pula o envio dos dSYMs com um aviso. O app não depende do pacote do Firebase direto: só
  do `CoreKitFirebase`.
- **Prova de regra do teste de arquitetura:** plante a violação num arquivo, rode `swift test --package-path
  Tools/ArchitectureRules` e desfaça; confira que o arquivo plantado voltou ao
  original antes de commitar (um `git checkout` encadeado já desfez edição não commitada, e não desfaz arquivo novo).
- **Harmonize em paralelo trava:** as suítes que usam o Harmonize sobre o disco são `@Suite(.serialized)` (o cache de
  arquivos dele roda em `concurrentPerform`); um teste novo dele entra numa dessas suítes.
- **String Catalog:** o `xcodebuild` da linha de comando não grava no `Localizable.xcstrings`; compile no Xcode (ou use
  o `StringCatalogEdit` do MCP do Xcode) e commite o arquivo.
- **Cor do app:** o asset é `Accent` (não `AccentColor`); o `.tint` vem do `.dsTheme(.default)` na raiz.
- **Publicação:** fastlane (`fastlane/`), com a chave da App Store Connect em `fastlane/.env` (fora do git). Lanes:
  `status` e `groups` (só leitura), `build` (build = último do TestFlight + 1), `upload`, `beta` (build + upload) e
  `release` (liga o build à versão e manda para revisão). Antes de `upload`, `beta` ou `release`, confirmar com o dono.
  O `build` recusa árvore suja ou commit fora do GitHub; o `upload` cria a tag `v<versão>+<build>` e o `release`, a
  `v<versão>` (e recusa um build sem a tag dele). As tags vão para o GitHub na hora (decisão 50).
- **Branches:** GitHub flow. Trabalho numa branch curta a partir da `main`, PR com o CI verde, merge e a branch
  apagada; nunca commit direto na `main` (sem branch protection no plano grátis: a regra é do processo). O GitHub
  apaga a branch no merge.

## Mutação numa máquina nova

- **A ferramenta** (uma vez, ~3 min): `git clone --depth 1 --branch v1.7.1 https://github.com/ericodx/swift-mutation-testing.git /tmp/smt && (cd /tmp/smt && swift build -c release) && mkdir -p ~/.local/bin && cp /tmp/smt/.build/release/swift-mutation-testing ~/.local/bin/`.
  Sem ela, o `Scripts/mutation.sh` para e mostra este comando.
- **O resto o script faz:** a cópia de trabalho em `~/Library/Caches/referenceapp-mutation`, o simulador "ReferenceApp Mutation" (criado se
  faltar; um simulador já usado pesa gigabytes que cada clone copia), a conferência de disco (6 GB livres), o
  marcador que tira do Spotlight a cópia, os builds e os clones (indexá-los travou o Mac em 27/11) e a limpeza dos
  clones no fim.
- **A primeira rodada é fria** (~10 min só de build); as seguintes reaproveitam o build e o cache.
- **Um trabalho pesado por vez:** a mutação do iOS com um Gradle rodando ao lado travou o Mac (27/11).

## Comandos

```sh
swift test --package-path Tools/ArchitectureRules   # as regras de arquitetura, em segundos
swiftlint lint --strict --baseline .swiftlint.baseline.json
cd App && xcodegen generate
xcodebuild -project ReferenceApp.xcodeproj -scheme ReferenceApp -destination 'platform=iOS Simulator,id=<UUID>' test
xcodebuild -project ReferenceApp.xcodeproj -scheme ReferenceAppUITests -destination 'platform=iOS Simulator,id=<UUID>' test
```
