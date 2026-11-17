# Arquitetura do Teste App (iOS e Android)

Como o app é organizado, onde mora cada tipo de regra e onde pôr uma coisa nova. **O TesteApp é o esqueleto de
todos os apps:** o `CLAUDE.md` global, a skill `novo-app-ios` e cada app seguem o que está aqui; o que um app tem a
mais (rede, login, widget) entra no `ARQUITETURA.md` dele, e as nuances (flags, armadilhas, decisões) no `CLAUDE.md`.
Quem muda a organização atualiza este documento na mesma entrega. As decisões tomadas na revisão de 2026-11-17, com
o porquê, o que foi descartado e o que muda no Homer, estão em [`DECISOES.md`](DECISOES.md).

> **Android:** o que vem marcado como **plano** ainda não existe. Quando o app Android nascer, este arquivo passa a
> ter um par idêntico na raiz dele, e mudança em um vai no outro.

O `CLAUDE.md` do projeto guarda o que é só dele (decisões, flags, armadilhas); aqui fica só a forma.

## Camadas

```
View  ──>  ViewModel  ──>  TesteAppStore (Data/: SwiftData, a fonte da verdade)
  │          │   ▲                  │
  │          │   └── values(read) ──┘   o fluxo: o valor atual, e de novo a cada gravação
  │          ├──>  serviço de sistema ou de terceiros (Services/)  ──>  SDK (Firebase)
  │          └──>  TesteAppRules (regra pura: só calcula)
  └── recebe a ViewModel pronta do Destination.resolve (Coordinator/)
```

| Camada | iOS | Android (plano) | O que mora ali |
|---|---|---|---|
| Tela | `Features/<Feature>/<Tela>/<Tela>View.swift` | `feature/<x>/<tela>/<Tela>Screen.kt` | Layout, foco, teclado, diálogos, Dynamic Type, acessibilidade, textos fixos. Nenhuma regra. |
| ViewModel | `<Tela>ViewModel.swift` (`@MainActor @Observable final class`) | `<Tela>ViewModel.kt` (`@HiltViewModel`, `StateFlow`) | Estado da tela (lido do store), regras de tela, textos que dependem de decisão, avisos, trava de toque duplo. |
| Dados | `Data/` (`TesteAppStore`, `StoreStream`, `Schema`) + `Features/<X>/Store+<X>.swift` | `data/` (Room) + `feature/<x>/data/` | A fonte da verdade: guardar, buscar, transformar objeto do banco em valor de tela, o fluxo de valores. Não conhece tela. |
| Regra pura | pacote `iOS/TesteAppRules/<Assunto>/` | módulo Kotlin `rules/` | Cálculo sem efeito. Só `Foundation`/`CryptoKit`; o tempo entra por parâmetro. |
| Serviços | `Services/<Assunto>/` | `core/<assunto>/` | Sistema e terceiros: telemetria, relógio, notificações, arquivos. |
| Visual comum | `DesignSystem/` | `designsystem/` | O que é visual e não é tela: ícones (`Symbol`), avisos comuns, layout, modificadores, `Components/`. |
| Composição | `App/` (`TesteAppApp`, `RootView`, `DependencyContainer/`) | `di/` (Hilt) | O único lugar que monta implementações e lê flags de launch. Nenhuma tela além da `RootView`. |
| Navegação | `Coordinator/` (`Destination.swift`, `MainTabView.swift`) | `feature/<x>/navigation/` | As rotas tipadas, a montagem de cada tela (o único lugar que monta ViewModel) e a casca da navegação (abas; num app com login, a da entrada também). |

A dependência só desce: a tela conhece a ViewModel; a ViewModel conhece o store, os serviços e o `TesteAppRules`; o
`TesteAppRules` não conhece ninguém; `Data/` não conhece tela (não importa SwiftUI, DSKit nem UIKit).

### Onde mora cada tipo de regra

- **Só calcula** (entra valor, sai valor, sem banco, SDK, `UserDefaults` nem relógio), ou se repete em duas telas:
  `TesteAppRules`, com teste (`swift test`, segundos no Mac). Android: `rules/` com JUnit.
- **De uma tela** (o que mostrar, quando habilitar o botão, qual texto mostrar, o aviso de que a gravação falhou): a
  ViewModel.
- **Do banco** (gravar, desfazer o que ficou pela metade, registrar a falha, o fluxo): o store, em `Data/`, e as
  escritas de cada assunto em `Features/<X>/Store+<X>.swift`. O store devolve se deu certo; quem avisa é a tela.
- **Texto montado a partir de objeto do banco**: `Data/`, nunca `DesignSystem/`.
- **Visual que não é tela** (ícones, avisos comuns, layout, modificadores, componentes): `DesignSystem/`.
- **Extensão de um tipo do sistema**: junto de quem usa; usada em dois lugares ou mais, na pasta que combina com o que
  ela é (visual em `DesignSystem/`, cálculo no `TesteAppRules`, sistema em `Services/`).
- Nada de `Utils/`, `Helpers/`, `Extensions/`, `Views/`, `ViewModels/` nem `Core/` (o teste de arquitetura barra), e
  nada de `Components/` na raiz de `Sources/`: cada coisa mora pelo que ela é, e uma pasta "de utilidades" vira gaveta.

## Composição: `App/`

`App/` tem só a raiz do app; toda tela, inclusive a que a raiz mostra sem rota, mora em `Features/`.

```
App/
├── TesteAppApp.swift       @main: pede o lançamento e aplica o tema
├── RootView.swift          .ready → as abas; .degraded → a tela de recuperação do banco
└── DependencyContainer/
    ├── DependencyContainer.swift          o núcleo: as raízes e o init que as liga, sem ligar nada
    ├── DependencyContainer+Live.swift     o app de verdade
    ├── DependencyContainer+Preview.swift  o app de mentira, idêntico no formato (#if DEBUG)
    └── DependencyContainer+Launch.swift   LaunchOptions, makeForLaunch() e AppLaunch
```

O que cada arquivo faz, na ordem em que roda ao abrir o app:

```
TesteAppApp (@main)
   └─ DependencyContainer.makeForLaunch()          ← +Launch
         ├─ hospedando testes / --uitests → .preview()        ← +Preview
         └─ senão                         → .live(options:)   ← +Live
                                              ├─ banco abriu → .ready(container)
                                              └─ não abriu   → .degraded
RootView
   ├─ .ready     → MainTabView (o app)
   └─ .degraded  → Destination.storeRecovery() (a tela de recuperação)
```

- **`+Launch`**: `LaunchOptions` lê **uma vez** os argumentos do processo (`--uitests`, `--seed`,
  `--force-degraded-store`) e se o app hospeda os testes de unidade; em Release é sempre "nenhuma opção". É o único
  arquivo que lê `ProcessInfo` (o teste de arquitetura barra o resto). `makeForLaunch()` escolhe o container (teste
  nunca toca no banco de verdade do simulador; `--seed` enche de exemplos) e devolve `AppLaunch` (`.ready(container)`
  ou `.degraded`), que a `RootView` lê.
- **`+Live`**: ajustes no `UserDefaults.standard`, telemetria Firebase (ligada ou não pela chave dos Ajustes),
  `reportScreens(to:)` (as telas vistas chegam à telemetria pela navegação, ver Telemetria) e o banco no arquivo pelo
  CoreKitPersistence. Banco que não abre devolve `nil`: nada é apagado nem recriado. É o único lugar que liga SDK e
  recurso real do aparelho.
- **`+Preview`**: a mesma classe, com banco em memória, ajustes num domínio separado e limpo (`"preview"`),
  telemetria que nunca liga e, se pedido, dados de exemplo. Serve aos `#Preview`, ao `--uitests` e ao app hospedando
  os testes de unidade. Todo em `#if DEBUG`, fora do app da loja.
- **Núcleo**: as raízes (store, ajustes, relógio, telemetria) e o `init` que as liga. O `+Live` e o `+Preview` chamam
  o mesmo `init`; por isso preview e testes rodam o código real do store.
- **Tema:** `.dsTheme(.default)` na raiz. O `DSTheme.default` já usa o `Color.accent` (o `Accent.colorset` do app
  substitui o do DSKit pelo nome) e aplica o `.tint`, que botões, toggles e links do SwiftUI leem; sem a chamada, eles
  ficam no azul do sistema (o asset se chama `Accent`, não `AccentColor`). Tema próprio (`DSTheme(...)`) só quando o
  app muda algo que o padrão não tem (o Homer tem `HomerTheme`); o `appName` do `DSTheme` não é lido por nenhum
  componente.

## Dados: o store é a fonte da verdade

O app tem banco local (SwiftData, versionado desde o `SchemaV1`). A tela não usa `@Query`, não segura `@Model` e não
guarda a lista "dela": lê o store.

- **O fluxo.** `store.values { leitura }` (`Data/StoreStream.swift`, sobre o `AsyncStream.observing` do CoreKit) roda a
  leitura da ViewModel agora e de novo a cada mudança no que ela tocou, descartando repetidos. A leitura transforma os
  `@Model` em valores (`State`, `…Row`, `Sendable & Equatable`); nenhum objeto do banco sai dela. O store lê o
  contador de gravações (`revision`) dentro do fluxo, para cada gravação contar; tela nenhuma lê `revision`.
- **A tela.** A ViewModel pinta o primeiro quadro no `init`, lendo o valor atual (ler não é efeito; nada de esqueleto
  piscando), e a View tem só `.task { await viewModel.observe() }`, que segue o fluxo enquanto a tela está na pilha.
  Sair corta a leitura; voltar reabre o `.task`. Nada de `onFirstAppear` para carregar.
- **Formulário** (editor, folha): lê uma vez ao abrir, por valor, com `.task { viewModel.load() }` numa linha só, e a
  ViewModel ignora a segunda chamada (voltar de um seletor não apaga o digitado). O foco inicial é da View
  (`.onAppear`, uma vez).
- **Gravação.** Toda escrita passa pelo store e termina em `save()`, que devolve `Bool` (as escritas também: `create`
  devolve o objeto ou `nil`, `update` e `delete` devolvem `Bool`). Salvar que falha desfaz o que ficou pela metade
  (`rollback`, para tentar de novo não duplicar), registra o erro na telemetria e devolve `false`. **Quem avisa é a
  ViewModel que gravou**: `notice = .saveFailed`, e a View dela tem `.dsToast($viewModel.notice)`. A tela fica aberta
  com o que foi digitado. Nada de aviso global guardado no store e mostrado pela raiz. Evento de telemetria só depois
  de gravar.
- **Escritas ao lado da feature.** `Data/TesteAppStore.swift` tem o comum (salvar, buscar); as escritas de cada assunto
  vão em `Features/<X>/Store+<X>.swift`. Método que o mock dos testes sobrescreve fica declarado na classe (Swift não
  sobrescreve método de extensão).
- **Protocolo só onde há troca real.** O store é a classe concreta: o mock dos testes é uma subclasse sobre um banco em
  memória com falha injetável. A telemetria tem protocolo (`TelemetryLogging`: Firebase no app, espião nos testes).
- **Outro processo gravando** (widget, App Intent): escute também `.NSPersistentStoreRemoteChange` no store.
- **Quando entrar dado de rede** (plano; o esqueleto não tem): um repositório por assunto em `Data/<Assunto>/`, cache em
  memória sobre os blocos `KeyedResource`/`PagedResource`, cada um um `SessionCache` (`snapshot(_:)` + `clear()`, com
  `values(_:)` de graça) montado no container dentro de `sessionCaches.keep(...)`, e o `SessionCaches.clear()` em todo
  fim de sessão. Carga idempotente no `observe()`, `refresh()` no `.refreshable` e no "Tentar de novo", gravação
  servidor primeiro e depois o cache, `invalidate()` em ação não repetível que deu timeout. Hoje o
  exemplo pronto é o do Homer (`~/homer.app.ios/Apps/Homer/Homer/Data/Cache/` e `Data/Session/`), com os testes de
  completude; o que for comum sobe para o CoreKit.
- **Android (plano):** o mesmo desenho em `Flow`: o Room entrega o fluxo, `values(read) =
  snapshot.map(read).distinctUntilChanged()`, a ViewModel monta `values(::read).onStart { load() }` com
  `stateInScreen`.

## Telas e ViewModels

- **Toda tela tem ViewModel**, mesmo a mais simples e a que a raiz mostra sem rota (`StoreRecoveryViewModel`: a
  conferência do arquivo entra pelo `init` como closure, e o texto do resultado é um `LocalizedStringResource`).
- **Toda ViewModel é montada em `Coordinator/`**: no `Destination.resolve`, um caso por rota; a tela sem rota tem a sua
  função ao lado (`Destination.storeRecovery()`, sem container e sem caso no enum). Preview pode montar uma dentro de `#if DEBUG`. O teste de arquitetura
  barra `XViewModel(` em qualquer outro lugar.
- A View guarda a ViewModel em `@State`, com `init(viewModel: @autoclosure @escaping () -> XViewModel)`. O `init` da
  ViewModel não tem efeito colateral (pode ler o valor atual para o primeiro quadro).
- **Componente** (`DesignSystem/Components/`) recebe dados e closures: não lê coordinator, navigator nem dependência
  do ambiente, e não cita `@Model`.

## Textos e localização

O centralizador de texto é o **String Catalog** (`Resources/Localizable.xcstrings`, idioma-fonte pt-BR). O SwiftUI usa
o próprio texto como chave (`Text("Nenhum item")`, `Button("Salvar")`, `Label("Itens", …)` recebem
`LocalizedStringKey`), o build extrai as chaves (`SWIFT_EMIT_LOC_STRINGS: YES`) e traduzir é preencher o catalog, sem
mudar código. Por isso não há enum de strings escrito à mão: ele afastaria o texto da tela, obrigaria a nomear cada
frase e não daria garantia que o catalog não dê (ele marca a frase nova e a que sumiu). Ícone é diferente (ver
Ícones): nome errado some calado, e o mesmo significado se repete em várias telas.

1. **Texto fixo da tela** (título, rótulo de botão, texto de estado vazio): literal na View.
2. **Texto que depende de decisão** (qual mensagem mostrar, texto montado com dados): na ViewModel, como
   `LocalizedStringResource` (ou `DSToastMessage`, para aviso), testado ali. Sai do catalog do mesmo jeito.
3. **Texto repetido em duas telas ou mais:** um lugar só em `DesignSystem/` (`DSToastMessage.saveFailed` em
   `Notices.swift`).
4. **Plural e variação:** no catalog ("Vary by Plural"), nunca `if count == 1` no código.
5. **Nunca** texto de produto montado por concatenação de `String` nem `String(format:)` fora do catalog.

**Preencher o catalog:** o `xcodebuild` pela linha de comando não grava no `.xcstrings`; ele se atualiza quando o app
compila no Xcode (ou pelo `StringCatalogEdit` do MCP do Xcode). Depois de mexer em texto, compile no Xcode e commite o
`.xcstrings`. Strings tipadas geradas do catalog (`Text(.chave)`, Xcode 26) só se o app tiver vários idiomas e
tradutores de fora: o custo é escrever cada chave no catalog antes de usar.

## Ícones: `DesignSystem/Symbol.swift`

Todo SF Symbol do app tem um nome **pelo significado**, não pela aparência (`Symbol.add`, `Symbol.retry`,
`Symbol.itemsTab`), num lugar só: trocar o ícone de "adicionar" é uma linha, e o mesmo significado usa o mesmo ícone
em todo o app. `Symbol.all` lista todos para o `SymbolTests`, que confere que cada nome existe no sistema (um nome
errado não quebra nada, só some da tela). O teste de arquitetura barra `systemImage: "…"` e `systemName: "…"`
literais fora do `Symbol.swift`. Ícone novo entra no enum e no `all`.

## DI

- **iOS:** um container só, `DependencyContainer` (`App/DependencyContainer/`), raiz de composição. Nasce de poucas
  raízes (o store, os ajustes, o relógio, a telemetria). Duas fábricas da mesma classe, `live(options:)` e
  `preview()`, e o `+Launch` escolhe (ver Composição). O `Destination.resolve` recebe o container e
  passa a cada ViewModel, pelo `init`, só o que ela usa; tela, store e serviço nunca veem o container (o teste de
  arquitetura só o deixa em `App/` e `Coordinator/`). Sem singleton nem service locator.
- **Android (plano):** Hilt, módulos em `di/`. Interface só onde há troca real (dublê em teste, mais de uma
  implementação, fronteira de SDK, aparelho, relógio); o resto é `class X @Inject constructor(...)`.

## Navegação

O `Navigator` do CoreKitNavigation (0.1.7) tem a navegação inteira; o app só declara as rotas e as telas.

- **`Destination`** (`Coordinator/Destination.swift`) concentra tudo: todas as rotas do app num enum só (as abas são
  casos dele), um `DeepLinkDestination`, e a montagem de cada tela no `resolve`. Não há builder por feature nem enum de
  rotas por feature. Cada rota diz:
  - **`tab`**: em qual aba ela mora (nil = a pilha de baixo, a do login num app com conta);
  - **`presentation`**: como aparece (`.push`, `.sheet`, `.fullScreenCover`), no app e no deep link igual. A tela
    chama só `coordinator.navigate(to:)`, sem `type:`;
  - **`replacesStack`** (padrão `false`): abrir a rota troca a pilha inteira em vez de empilhar (a conversa do Homer);
  - **`init?(url:)`**: qual URL a abre (`testeapp://item/<id>` e `testeapp://item/new` abrem o editor; o esquema está
    em `CFBundleURLTypes` no `project.yml`);
  - **`routeName`**: o nome fixo da tela, sem dado (ids são UUID, nunca nome), lido pela telemetria e pelo crash
    reporter.
- **`Destination.resolve(_:dependencies:)`** monta cada tela a partir da rota: cria a ViewModel com o que ela usa do
  container e a entrega à View. A tela sem rota tem a sua função ao lado (`Destination.storeRecovery()`).
- **Quando o `Destination` crescer demais** (passou de umas 30 rotas, ou o `resolve` ficou difícil de ler): cada
  feature ganha o seu enum de rotas com uma função `screen(_ dependencies:)` que monta as telas dela, em
  `Coordinator/Navigation/<Feature>Navigation.swift`, e o `Destination` fica com um caso por feature
  (`case item(ItemRoute)`, e no `resolve`, `case .item(let route): route.screen(dependencies)`). A raiz da aba vira
  um caso do enum da feature. Não se cria um tipo "builder" à parte: quem monta a tela é a própria rota. Num app
  grande (o Homer) esse é o formato desde o início.
- **`MainTabView`** (`Coordinator/`) é a casca das abas: navegação, não tela (sem ViewModel, sem regra). Recebe o
  container da raiz (`MainTabView(dependencies:)`), tem o `Navigator` em `@State` e um `NavigationTab` por aba dentro
  do `TabNavigationRoot(navigator)`, e cada aba pede as telas ao `Destination.resolve`. Sem genérico, sem closure,
  sem tipo intermediário entre a raiz e as abas. Por morar em `Coordinator/`, pode ter o container. Cada aba ganha a sua pilha (`Coordinator`) na primeira vez que aparece; a casca não declara um
  coordinator por aba.
- **Deep link:** `.onOpenURL { navigator.open($0) }`. O `Navigator` troca de aba, fecha folha ou cover aberta na pilha,
  e leva a rota do jeito que ela diz: a própria aba volta à raiz, a tela que já está no topo fica, `replacesStack`
  troca a pilha, o resto aparece pela `presentation`. A gramática da URL e SDKs de link (Branch, Airship) ficam no
  app; segurar, descartar, consumir uma vez e decidir a pilha ficam no CoreKit.
- **App com login** (o TesteApp não tem; o Homer é o exemplo): a pilha de baixo (`navigator.root`) é a entrada (login, cadastro,
  senha), e as abas abrem por cima numa `fullScreenCover` ao logar, herdando o mesmo `Navigator` pelo ambiente.
  `navigator.holdLinks(until: { sessão restaurada e sem tela de atualização })` segura os links das abas até poder
  abrir (eles esperam em `heldLink` e abrem sozinhos quando a condição muda); `discardHeldLink()` quando a sessão
  acaba; `SessionObserver(navigator:)` zera as abas (`reset()`) depois que a cover do logout fecha. Menu lateral do
  iPad: cada seção é uma "aba" do mesmo `Navigator`.
- A tela navega pelo `Coordinator` da sua pilha, no ambiente (`@Environment(AppCoordinator.self)`); componente nunca
  lê coordinator nem navigator.
- **Android (plano):** Navigation 3 com o `Navigator` do CoreKit-Android; `feature/<x>/navigation/<X>Navigation.kt`
  com a `sealed interface XKey : NavKey` e as entradas. A tela recebe callbacks; quem navega é a entrada.

## Telemetria

- Eventos numa lista fechada (`enum AppEvent`, `Services/Telemetry/`), enviados depois de gravar. Nunca nome, texto
  digitado, endereço nem nada que identifique alguém, nem no Crashlytics. Chave nos Ajustes para desligar.
- **As telas vistas chegam sozinhas pela navegação:** o `+Live` chama `reportScreens(to:)`, que liga o
  `NavigationDiagnostics` do CoreKit (ele relata cada rota visível: aba, push, folha, cover) a `telemetry.screen`, com
  o `routeName` da rota. Nenhuma tela se relata (nada de `.screenView("…")` nem rastreador no ambiente); tela nova é
  contada sem ninguém lembrar. A tela sem rota (recuperação do banco) não aparece, e ali não há telemetria ligada
  mesmo. O relato automático de tela do Firebase fica desligado (`FirebaseAutomaticScreenReportingEnabled: false`): os
  nomes que o SwiftUI dá não dizem nada.
- O `NavigationDiagnostics` guarda **um** observador. App com crash reporter que também o lê (o Sentry do Homer) liga
  os dois num observador só.

## Mapa das pastas (iOS)

```
iOS/
├── TesteAppRules/                   regras puras (SwiftPM, `swift test` no Mac), uma pasta por assunto
└── App/                            projeto XcodeGen (`project.yml`; o .xcodeproj é gerado)
    ├── Sources/App                 só a raiz: TesteAppApp, RootView e DependencyContainer/ (núcleo, +Live, +Preview,
    │                               +Launch); nenhuma tela além da RootView (o teste de arquitetura barra)
    ├── Sources/Coordinator         Destination (as rotas, o resolve que monta cada tela, storeRecovery()) e MainTabView (a
    │                               casca das abas); só aqui se monta ViewModel. App grande: + Navigation/<Feature>Navigation
    ├── Sources/Features            <Feature>/<Tela>/<Tela>View + <Tela>ViewModel, e <Feature>/Store+<Feature>.swift;
    │                               só telas, e toda tela tem ViewModel: Items, Settings, StoreRecovery
    ├── Sources/DesignSystem        o visual que não é tela: Symbol (ícones), Notices (avisos comuns), Layout
    │                               (readableWidth, screenBackground) e Components/ (views de duas telas ou mais)
    ├── Sources/Data                SwiftData (SchemaV1 + MigrationPlan), TesteAppStore, StoreStream, StoreFactory, SampleData,
    │                               Settings/AppSettings (preferências); não importa SwiftUI, DSKit nem UIKit
    ├── Sources/Services            Telemetry (lista fechada AppEvent; as telas chegam sozinhas pelo nome da rota), Clock
    ├── Shared/A11y                 identificadores de acessibilidade (compilados no app e nos UI tests)
    ├── Resources                   Localizable.xcstrings (String Catalog), Assets (Accent, OnAccent, AppIcon)
    ├── Tests                       espelha Sources: App/, Coordinator/, Features/<Feature>/<Tela>/, Data/, DesignSystem/,
    │                               Mocks/, Architecture/
    └── UITests                     XCUITest
```

Pastas proibidas em `Sources/`: `Views/`, `ViewModels/`, `Core/`, `Utils/`, `Helpers/`, `Extensions/` (o teste de
arquitetura falha se aparecerem). `Shared/` é só o que o app e os UI tests compilam juntos.

## Mapa das pastas (Android, plano)

```
app/src/main/kotlin/<pacote>/
  app/                  Application, MainActivity, abas e NavHost
  feature/<x>/<tela>/   <Tela>Screen.kt (com os composables privados) + <Tela>ViewModel.kt
  feature/<x>/navigation/  <X>Navigation.kt: sealed interface XKey : NavKey e as entradas (xEntries)
  feature/<x>/data/     as escritas do assunto
  data/                 Room, o repositório base
  designsystem/         ícones, avisos comuns, modificadores, components/
  core/<assunto>/       telemetria e SDKs
  di/                   módulos do Hilt
rules/                  regras puras (as mesmas pastas do TesteAppRules)
```

## Uma ação de ponta a ponta: "Salvar item"

1. `ItemEditorView` chama `viewModel.save()` no botão Salvar.
2. `ItemEditorViewModel.save()` confere a trava `isClosing` e a regra do pacote (`ItemTitle.isValid`), e chama
   `store.createItem(...)` (`Features/Items/Store+Items.swift`), que normaliza o título pelo `ItemTitle`.
3. `TesteAppStore.save()` grava e soma 1 em `revision`; se falhar, desfaz, registra o erro e devolve `false`; a
   ViewModel põe `notice = .saveFailed`, o toast aparece na folha e ela fica aberta com o texto.
4. Gravou: o evento `item_created` vai para a telemetria.
5. A lista, aberta por baixo, segue `store.values`: a gravação roda de novo a leitura dela e a linha aparece. Ninguém
   avisa a lista.
6. `save()` devolveu `true`: a folha fecha.
7. Testes: `Store+ItemsTests` (normalização, evento só depois de gravar), `TesteAppStoreTests` (falha que desfaz e
   registra, o fluxo que leva a gravação), `ItemEditorViewModelTests` (trava, validação, folha aberta e aviso na
   falha) e `ItemListViewModelTests` (primeiro quadro, `observe()`, linha que não apagou fica e avisa, a ViewModel
   solta ao sair).

## Toque duplo (`SingleFlight`)

Toda ação assíncrona que grava, envia, apaga, abre ou pergunta passa por um `SingleFlight` do CoreKit
(`KeyedSingleFlight` para ação de linha), e o botão lê `isRunning`; nada de `isSaving` escrito à mão. A ViewModel que
usa tem o teste "dois toques, uma chamada". O Salvar síncrono que fecha a folha tem a trava de mão única `isClosing`
na ViewModel (depois de um salvar que deu certo, o segundo é ignorado; um que falhou pode ser tentado de novo). O
esqueleto só tem gravações síncronas no SwiftData; o primeiro `SingleFlight` entra com a primeira ação assíncrona
(exportar, compartilhar, pedir permissão, enviar).

## Onde pôr uma coisa nova

| Coisa nova | iOS | Android (plano) |
|---|---|---|
| Tela | `Features/<Feature>/<Tela>/<Tela>View.swift` + `<Tela>ViewModel.swift`; o caso no `Destination` (com `tab`, `presentation` e `routeName`) e no `resolve` | `feature/<x>/<tela>/` + chave e entrada em `navigation/` |
| Tela que a raiz mostra sem rota | `Features/<F>/` com ViewModel; uma função estática no `Destination` que a monta | `feature/<x>/` |
| Folha ou cover | a `presentation` da rota; a tela chama `navigate(to:)` sem `type:` | a entrada |
| Deep link | `init?(url:)` do `Destination` + teste em `Tests/Coordinator/DestinationTests.swift`; o esquema em `CFBundleURLTypes` do `project.yml` | `navigation/` |
| Subview de uma tela só | `private` no arquivo da View da tela | composable `private` no arquivo da tela |
| View usada por duas telas | `DesignSystem/Components/<Nome>.swift`, recebendo valores e closures | `designsystem/components/` |
| Ícone (SF Symbol) | um nome por significado em `DesignSystem/Symbol.swift` e em `Symbol.all` | `designsystem/` |
| Aviso comum, tamanho, modificador | `DesignSystem/` (`Notices.swift`, `Layout.swift`) | `designsystem/` |
| Aviso de uma tela | `notice` na ViewModel + `.dsToast($viewModel.notice)` na View | `StateFlow` da ViewModel |
| Texto fixo | literal na View; o catalog traduz | `strings.xml` |
| Texto que depende de decisão | `LocalizedStringResource` na ViewModel, testado ali | `StringRes` na ViewModel |
| Plural | "Vary by Plural" no catalog | `plurals` |
| Regra que só calcula, ou repetida em duas telas | `TesteAppRules/Sources/TesteAppRules/<Assunto>/` + teste em `Tests/TesteAppRulesTests/<Assunto>/` | `rules/` + JUnit |
| Extensão de um tipo do sistema | junto de quem usa; de dois ou mais, na pasta que combina com ela | idem |
| Escrita no banco | `Features/<Feature>/Store+<Feature>.swift`, devolvendo se deu certo (declarada na classe se o mock a sobrescreve) | `feature/<x>/data/` |
| Campo novo no banco | `SchemaV2` + estágio de migração; nunca editar o `SchemaV1` | migração do Room |
| Dados novos numa tela | na leitura da ViewModel, como campo do `State` ou de um `…Row`; a View nunca recebe `@Model` | no `read` do `values` |
| Dado lido do servidor | repositório em `Data/<Assunto>/` sobre os blocos do cache, `SessionCache`, `sessionCaches.keep(...)` (ver Dados) | `data/<x>/`, `SnapshotCache`, `@IntoSet` |
| Serviço do sistema ou de terceiros | `Services/<Assunto>/`, com protocolo só se houver troca real (dublê em teste, SDK), ligado no `DependencyContainer` | `core/<assunto>/`, ligado em `di/` |
| Dependência nova de uma tela | o builder passa ao `init` da ViewModel o que o container já tem; raiz nova entra no `init` do container e nas duas fábricas | `@Inject` no construtor da ViewModel |
| Flag de launch de debug | `LaunchOptions`, lida só em `DependencyContainer+Launch.swift`, e anotada no `CLAUDE.md` do projeto | lida só em `di/` |
| Evento de telemetria | a lista fechada `AppEvent` (nunca dado que identifique alguém) | o mesmo catálogo |
| Tela na telemetria | nada: chega pelo `routeName` da rota | idem |
| Teste de ViewModel | `Tests/Features/<Feature>/<Tela>/<Tela>ViewModelTests.swift` | `test/.../feature/<x>/<tela>/` |
| Padrão não visual que outro app repete | CoreKit (tag nova), nunca cópia aqui | CoreKit-Android |
| Padrão visual que outro app repete | DSKit (tag nova) | DSKit-Android |

## Testes: cada regra testada uma vez, onde ela mora

| Suíte | Onde | O que cobre |
|---|---|---|
| Regras | `iOS/TesteAppRules/Tests/` (`swift test`) | o cálculo puro |
| Dados | `iOS/App/Tests/Data/`, `Tests/Features/<X>/Store+<X>Tests.swift` | gravar, desfazer e registrar na falha, o fluxo que leva cada gravação, as escritas do assunto |
| ViewModels | `iOS/App/Tests/Features/<Feature>/<Tela>/` | o que é da tela: estado derivado, textos, validação, qual ação chama o quê, trava, falha que mantém a tela e avisa, a ViewModel solta ao sair |
| Navegação | `iOS/App/Tests/Coordinator/DestinationTests.swift` | as URLs que viram rota (e as que não), `tab` e `presentation` |
| Composição | `iOS/App/Tests/App/ScreenReportingTests.swift` | as telas chegam à telemetria pelo nome da rota |
| Visual comum | `iOS/App/Tests/DesignSystem/SymbolTests.swift` | cada SF Symbol existe |
| Arquitetura | `iOS/App/Tests/Architecture/` | as regras abaixo |
| Fluxos | `iOS/App/UITests/` (`-scheme TesteAppUITests`) | o caminho principal, com `--uitests` |

O teste da ViewModel não repete a regra do store nem a do pacote: para tirar um teste repetido, aponte o que cobre a
regra e prove com uma mutação. Esperas pelo fluxo com `eventually` do CoreKitTesting. O mock do banco
(`Tests/Mocks/TesteAppStoreMock.swift`) é o store real em memória com `failsSave`; a telemetria nos testes é o
`TelemetrySpy` (eventos, erros, telas). Testes espelham as pastas de código, com o nome da tela ou da parte, nunca o
da rodada.

## Teste de arquitetura

`Tests/Architecture/ArchitectureTests.swift` usa o `ArchitectureCheck` do `CoreKitTesting` sobre o código de produção
(os ramos `#if DEBUG`, onde vivem os previews e o container de preview, ficam de fora, com as linhas mantidas) e falha
com arquivo e linha quando:

- uma View de tela ou um componente cita um `@Model` (os nomes vêm do código); uma ViewModel expõe à View um membro
  não privado que cita um `@Model`;
- uma tela lê `.revision`; aparece `@Query`; uma View ou ViewModel importa SwiftData ou lê `\.modelContext`;
- uma View ou ViewModel lê `Date()`, `Date.now`, `UserDefaults.standard` ou `NotificationCenter.default`;
- uma ViewModel é montada (`XViewModel(`) fora de `Coordinator/`; uma View monta store ou serviço;
- uma View carrega com `onFirstAppear`, ou chama `viewModel.load(` fora de um `.task { … }` de uma linha (a regra lê
  linha a linha);
- um componente (`DesignSystem/Components/`) lê do ambiente o coordinator, o navigator ou uma dependência;
- o `DependencyContainer` aparece fora de `App/` e `Coordinator/`;
- alguém fora de `DependencyContainer+Launch.swift` lê os argumentos do processo;
- aparece uma tela (`struct …: View`) em `App/` além da `RootView`;
- `Data/` importa SwiftUI, DSKit ou UIKit;
- aparece `systemImage: "…"` ou `systemName: "…"` literal fora de `DesignSystem/Symbol.swift`;
- uma notificação é postada ou observada fora de `Services/`;
- entra Combine, `ObservableObject`/`@Published` ou `catch { }` vazio;
- aparece pasta `Views/`, `ViewModels/`, `Core/`, `Utils/`, `Helpers/` ou `Extensions/`.

Testes ao lado conferem que as regras enxergam as telas, plantam uma violação por regra (cada uma tem de voltar com o
nome dela) e conferem que as formas permitidas passam. **Regra nova entra no teste junto com o texto daqui e com a sua
violação plantada**; para provar no código de verdade, plante a violação num arquivo, rode só `ArchitectureTests` e
desfaça (ver a armadilha do `xcodebuild` no `CLAUDE.md`).
