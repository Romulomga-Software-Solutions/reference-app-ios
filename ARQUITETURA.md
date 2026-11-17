# Arquitetura do Teste App (iOS e Android)

Como o app é organizado, onde mora cada tipo de regra e onde pôr uma coisa nova. Segue a seção "Arquitetura de apps
iOS e Android (padrão do Homer)" do `CLAUDE.md` global; a referência do desenho é o `~/homer.app.ios/ARQUITETURA.md`,
e o modelo com banco local é o `~/MinhaMicroArea`. Quem muda a organização atualiza este documento na mesma entrega.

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
  └── recebe a ViewModel pronta do builder de Coordinator/Navigation
```

| Camada | iOS | Android (plano) | O que mora ali |
|---|---|---|---|
| Tela | `Features/<Feature>/<Tela>/<Tela>View.swift` | `feature/<x>/<tela>/<Tela>Screen.kt` | Layout, foco, teclado, diálogos, Dynamic Type, acessibilidade. Nenhuma regra. |
| ViewModel | `<Tela>ViewModel.swift` (`@MainActor @Observable final class`) | `<Tela>ViewModel.kt` (`@HiltViewModel`, `StateFlow`) | Estado da tela (lido do store), regras de tela, textos, trava de toque duplo. |
| Dados | `Data/` (`TesteAppStore`, `StoreStream`, `Schema`) + `Features/<X>/Store+<X>.swift` | `data/` (Room) + `feature/<x>/data/` | A fonte da verdade: guardar, buscar, transformar objeto do banco em valor de tela, o fluxo de valores. |
| Regra pura | pacote `iOS/TesteAppRules/<Assunto>/` | módulo Kotlin `rules/` | Cálculo sem efeito. Só `Foundation`/`CryptoKit`; o tempo entra por parâmetro. |
| Serviços | `Services/<Assunto>/` | `core/<assunto>/` | Sistema e terceiros: telemetria, relógio, notificações, arquivos. |
| Composição | `App/` (`DependencyContainer` e as fábricas `live`/`preview`) | `di/` (Hilt) | O único lugar que monta implementações e lê flags de launch. |
| Navegação | `Coordinator/` | `feature/<x>/navigation/` | Rotas tipadas e builders de tela. |

A dependência só desce: a tela conhece a ViewModel; a ViewModel conhece o store, os serviços e o `TesteAppRules`; o
`TesteAppRules` não conhece ninguém.

### Onde mora cada tipo de regra

- **Só calcula** (entra valor, sai valor, sem banco, SDK, `UserDefaults` nem relógio), ou se repete em duas telas:
  `TesteAppRules`, com teste (`swift test`, segundos no Mac). Android: `rules/` com JUnit.
- **De uma tela** (o que mostrar, quando habilitar o botão, qual texto, o aviso de que a gravação falhou): a ViewModel.
- **Do banco** (gravar, desfazer o que ficou pela metade, registrar a falha, o fluxo): o store, em `Data/`, e as
  escritas de cada assunto em `Features/<X>/Store+<X>.swift`.
- **Texto montado a partir de objeto do banco**: `Data/`, nunca `DesignSystem/`.
- **Visual que não é tela** (ícones em `Symbol`, avisos comuns, layout, modificadores, componentes): `DesignSystem/`.
  Nada de `Utils/`, `Helpers/` nem `Extensions/` (o teste de arquitetura barra): cada coisa mora pelo que ela é.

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
- **Gravação.** Toda escrita passa pelo store e termina em `save()`. Salvar que falha desfaz o que ficou pela metade
  (`rollback`), registra o erro e devolve `false`; quem avisa é a ViewModel que gravou (`notice = .saveFailed`, o
  toast "Não foi possível salvar. Tente de novo." na própria tela), e a tela fica aberta com o que foi digitado.
  `Data/` não importa SwiftUI, DSKit nem UIKit (o teste de arquitetura barra). Telemetria só depois de gravar.
- **Escritas ao lado da feature.** `Data/TesteAppStore.swift` tem o comum (salvar, buscar); as escritas de cada assunto
  vão em `Features/<X>/Store+<X>.swift`. Método que o mock dos testes sobrescreve fica declarado na classe.
- **Protocolo só onde há troca real.** O store é a classe concreta: o mock dos testes é uma subclasse sobre um banco em
  memória com falha injetável. A telemetria tem protocolo (`TelemetryLogging`: Firebase no app, espião nos testes).
- **Outro processo gravando** (widget, App Intent): escute também `.NSPersistentStoreRemoteChange` no store.
- **Quando entrar dado de rede** (plano; o esqueleto não tem): um repositório por assunto em `Data/<Assunto>/`, cache em
  memória sobre os blocos `KeyedResource`/`PagedResource`, cada um um `SessionCache` (`snapshot(_:)` + `clear()`, com
  `values(_:)` de graça) montado no container dentro de `sessionCaches.keep(...)`, e o `SessionCaches.clear()` em todo
  fim de sessão. Carga idempotente no `observe()`, `refresh()` no `.refreshable` e no "Tentar de novo", gravação
  servidor primeiro e depois o cache, `invalidate()` em ação não repetível que deu timeout. Copie de
  `~/homer.app.ios/Apps/Homer/Homer/Data/Cache/` e `Data/Session/`, com os testes de completude.
- **Android (plano):** o mesmo desenho em `Flow`: o Room entrega o fluxo, `values(read) =
  snapshot.map(read).distinctUntilChanged()`, a ViewModel monta `values(::read).onStart { load() }` com
  `stateInScreen`.

## Mapa das pastas (iOS)

```
iOS/
├── TesteAppRules/                   regras puras (SwiftPM, `swift test` no Mac), uma pasta por assunto
└── App/                            projeto XcodeGen (`project.yml`; o .xcodeproj é gerado)
    ├── Sources/App                 só a raiz: TesteAppApp, RootView e DependencyContainer/ (núcleo, +Live, +Preview,
    │                               +Launch com o LaunchOptions); nenhuma tela além da RootView (o teste de arquitetura barra)
    ├── Sources/Coordinator         Destination (+ resolve), Navigation/<Feature>Navigation (enum + builder); só aqui se monta
    │                               ViewModel, inclusive a da tela que a raiz mostra sem rota (StoreRecoveryNavigation)
    ├── Sources/Features            <Feature>/<Tela>/<Tela>View + <Tela>ViewModel, e <Feature>/Store+<Feature>.swift;
    │                               toda tela mora aqui, inclusive a que a raiz mostra sem rota (StoreRecovery)
    ├── Sources/DesignSystem        o visual que não é tela: Symbol (ícones), Notices, Layout e Components/ (views de
    │                               duas telas ou mais, recebendo valores e closures)
    ├── Sources/Data                SwiftData (SchemaV1 + MigrationPlan), TesteAppStore, StoreStream, StoreFactory, SampleData,
    │                               Settings/AppSettings (preferências)
    ├── Sources/Services            Telemetry (lista fechada AppEvent; as telas chegam sozinhas pelo nome da rota), Clock
    ├── Shared/A11y                 identificadores de acessibilidade (app e UI tests)
    ├── Tests                       espelha Sources: Features/<Feature>/<Tela>/, Data/, Mocks/, Architecture/
    └── UITests                     XCUITest
```

Pastas proibidas: `Views/`, `ViewModels/`, `Core/` (o teste de arquitetura falha se aparecerem).

## Mapa das pastas (Android, plano)

```
app/src/main/kotlin/<pacote>/
  app/                  Application, MainActivity, abas e NavHost
  feature/<x>/<tela>/   <Tela>Screen.kt (com os composables privados) + <Tela>ViewModel.kt
  feature/<x>/navigation/  <X>Navigation.kt: sealed interface XKey : NavKey e as entradas (xEntries)
  feature/<x>/data/     as escritas do assunto
  data/                 Room, o repositório base
  core/<assunto>/       telemetria e SDKs
  di/                   módulos do Hilt
rules/                  regras puras (as mesmas pastas do TesteAppRules)
```

## DI

- **iOS:** um container só, `DependencyContainer` (`App/`), raiz de composição. Nasce de poucas raízes (o store, os
  ajustes, o relógio, a telemetria). Duas fábricas da mesma classe: `live(options:)` (`+Live`, o app; nil quando o
  banco não abriu, e a raiz mostra a tela de recuperação) e `preview()` (`+Preview`, `#if DEBUG`: o store real sobre
  um banco em memória, ajustes num domínio limpo e telemetria desligada, para previews, `--uitests` e o app hospedando
  os testes de unidade). O `+Launch` é o único que lê os argumentos do processo (`LaunchOptions`) e escolhe o
  container. Os builders de `Coordinator/Navigation/` recebem o container e passam a cada ViewModel, pelo `init`, só o
  que ela usa; tela, store e serviço nunca veem o container (o teste de arquitetura só o deixa em `App/` e
  `Coordinator/`). Sem singleton nem service locator.
- **Android (plano):** Hilt, módulos em `di/`. Interface só onde há troca real (dublê em teste, mais de uma
  implementação, fronteira de SDK, aparelho, relógio); o resto é `class X @Inject constructor(...)`.

## Navegação

- **iOS:** o `Navigator` do CoreKitNavigation tem a navegação inteira: uma pilha por aba (criada na primeira vez que
  a aba aparece), a aba selecionada e, num app com login, a pilha de baixo (a entrada, sob a cover das abas). O
  `Destination` raiz (as abas são casos) diz de cada rota onde ela mora (`tab`) e qual URL a abre (`init?(url:)`);
  cada feature tem um arquivo em `Coordinator/Navigation/<Feature>Navigation.swift` com o enum de rotas e o builder. A
  `MainTabView` tem o `Navigator` e um `NavigationTab` por aba; a raiz lhe entrega uma closure `screen`
  (`{ Destination.resolve($0, dependencies:) }`), e a casca nunca vê o container. Deep link: `.onOpenURL { navigator.open($0) }`
  troca de aba e leva a rota à pilha certa, do jeito que ela diz que aparece (`presentation`: o editor é folha, no app
  e no link; a tela chama só `coordinator.navigate(to:)`). `testeapp://item/<id>` abre o editor. A tela navega pelo coordinator da
  sua pilha, no ambiente; componente nunca lê coordinator nem navigator.
- **Android (plano):** Navigation 3 com o `Navigator` do CoreKit-Android; `feature/<x>/navigation/<X>Navigation.kt`
  com a `sealed interface XKey : NavKey` e as entradas. A tela recebe callbacks; quem navega é a entrada.

## Uma ação de ponta a ponta: "Salvar item"

1. `ItemEditorView` chama `viewModel.save()` no botão Salvar.
2. `ItemEditorViewModel.save()` confere a trava `isClosing` e a regra do pacote (`ItemTitle.isValid`), e chama
   `store.createItem(...)` (`Features/Items/Store+Items.swift`), que normaliza o título pelo `ItemTitle`.
3. `TesteAppStore.save()` grava e soma 1 em `revision`; se falhar, desfaz, registra o erro e devolve `false`; a ViewModel
   mostra o aviso e a folha fica aberta com o texto.
4. Gravou: o evento `item_created` vai para a telemetria.
5. A lista, aberta por baixo, segue `store.values`: a gravação roda de novo a leitura dela e a linha aparece. Ninguém
   avisa a lista.
6. `save()` devolveu `true`: a folha fecha.
7. Testes: `Store+ItemsTests` (normalização, evento só depois de gravar), `TesteAppStoreTests` (falha que desfaz e
   registra, o fluxo que leva a gravação), `ItemEditorViewModelTests` (trava, validação, folha aberta e aviso na falha) e
   `ItemListViewModelTests` (primeiro quadro, `observe()`, a ViewModel solta ao sair).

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
| Tela | `Features/<Feature>/<Tela>/<Tela>View.swift` + `<Tela>ViewModel.swift`; rota e builder em `Coordinator/Navigation/<Feature>Navigation.swift`; o caso em `Destination` e no `resolve` | `feature/<x>/<tela>/` + chave e entrada em `navigation/` |
| Subview de uma tela só | `private` no arquivo da View da tela | composable `private` no arquivo da tela |
| View usada por duas telas | `DesignSystem/Components/<Nome>.swift`, recebendo valores e closures | `components/` |
| Ícone (SF Symbol) | um nome por significado em `DesignSystem/Symbol.swift` (o `SymbolTests` confere que existe) | — |
| Aviso, tamanho, modificador comum | `DesignSystem/` | `designsystem/` |
| Cálculo puro (formatar, validar) | `TesteAppRules` | `rules/` |
| Extensão de um tipo do sistema | junto de quem usa; de dois ou mais, na pasta que combina com ela | idem |
| Regra que só calcula, ou repetida em duas telas | `TesteAppRules/Sources/TesteAppRules/<Assunto>/` + teste em `Tests/TesteAppRulesTests/<Assunto>/` | `rules/` + JUnit |
| Escrita no banco | `Features/<Feature>/Store+<Feature>.swift` (declarada na classe se o mock a sobrescreve) | `feature/<x>/data/` |
| Campo novo no banco | `SchemaV2` + estágio de migração; nunca editar o `SchemaV1` | migração do Room |
| Dados novos numa tela | na leitura da ViewModel, como campo do `State` ou de um `…Row`; a View nunca recebe `@Model` | no `read` do `values` |
| Dado lido do servidor | repositório em `Data/<Assunto>/` sobre os blocos do cache, `SessionCache`, `sessionCaches.keep(...)` (ver Dados) | `data/<x>/`, `SnapshotCache`, `@IntoSet` |
| Serviço do sistema ou de terceiros | `Services/<Assunto>/`, com protocolo só se houver troca real (dublê em teste, SDK), ligado no `DependencyContainer` | `core/<assunto>/`, ligado em `di/` |
| Dependência nova de uma tela | o builder passa ao `init` da ViewModel o que o container já tem; raiz nova entra no `init` do container e nas duas fábricas | `@Inject` no construtor da ViewModel |
| Flag de launch de debug | `LaunchOptions`, lida só em `DependencyContainer+Launch.swift` | lida só em `di/` |
| Evento de telemetria | a lista fechada `AppEvent` (nunca dado que identifique alguém) | o mesmo catálogo |
| Teste de ViewModel | `Tests/Features/<Feature>/<Tela>/<Tela>ViewModelTests.swift` | `test/.../feature/<x>/<tela>/` |
| Padrão não visual que outro app repete | CoreKit (tag nova), nunca cópia aqui | CoreKit-Android |

## Testes: cada regra testada uma vez, onde ela mora

| Suíte | Onde | O que cobre |
|---|---|---|
| Regras | `iOS/TesteAppRules/Tests/` (`swift test`) | o cálculo puro |
| Dados | `iOS/App/Tests/Data/`, `Tests/Features/<X>/Store+<X>Tests.swift` | gravar, desfazer na falha, avisar, o fluxo que leva cada gravação, as escritas do assunto |
| ViewModels | `iOS/App/Tests/Features/<Feature>/<Tela>/` | o que é da tela: estado derivado, textos, validação, qual ação chama o quê, trava, falha que mantém a tela, a ViewModel solta ao sair |
| Arquitetura | `iOS/App/Tests/Architecture/` | as regras abaixo |
| Fluxos | `iOS/App/UITests/` (`-scheme TesteAppUITests`) | o caminho principal, com `--uitests` |

O teste da ViewModel não repete a regra do store nem a do pacote: para tirar um teste repetido, aponte o que cobre a
regra e prove com uma mutação. Esperas pelo fluxo com `eventually` do CoreKitTesting. O mock do banco
(`Tests/Mocks/TesteAppStoreMock.swift`) é o store real em memória com `failsSave`.

## Teste de arquitetura

`Tests/Architecture/ArchitectureTests.swift` usa o `ArchitectureCheck` do `CoreKitTesting` sobre o código de produção
(os ramos `#if DEBUG`, onde vivem os previews e o container de preview, ficam de fora, com as linhas mantidas) e falha
com arquivo e linha quando: uma View de tela ou um componente cita um `@Model` (os nomes vêm do código); uma ViewModel
expõe à View um membro não privado que cita um `@Model`; uma tela lê `.revision`; aparece `@Query`; uma View ou
ViewModel importa SwiftData, lê `\.modelContext`, `Date()`, `Date.now`, `UserDefaults.standard` ou
`NotificationCenter.default`; uma View monta ViewModel, store ou serviço, ou carrega com `onFirstAppear`, ou chama
`viewModel.load(` fora de um `.task { … }` de uma linha (a regra lê linha a linha); um componente lê o coordinator ou uma dependência do ambiente; o
`DependencyContainer` aparece fora de `App/` e `Coordinator/`; alguém fora de `DependencyContainer+Launch.swift` lê os
argumentos do processo; uma notificação é postada ou observada fora de `Services/`; entra Combine, `ObservableObject`
ou `catch { }` vazio; volta pasta `Views/`, `ViewModels/` ou `Core/`. Testes ao lado conferem que as regras enxergam
as telas, plantam uma violação por regra (cada uma tem de voltar com o nome dela) e conferem que as formas permitidas
passam. Regra nova entra no teste junto com o texto daqui e com a sua violação plantada.
