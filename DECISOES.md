# Decisões da revisão do ReferenceApp (2026-11-17)

O dono revisou o ReferenceApp ponto a ponto. **O ReferenceApp é o esqueleto de todos os apps** (Homer, Minha Micro Área,
Recibo Já, Canetto, MagicPick e os que vierem): todos seguem a mesma arquitetura, e cada um guarda só as suas poucas
nuances no próprio `CLAUDE.md`. Cada decisão abaixo tem o que mudou, por quê, o que foi descartado e o que conferir
em cada app ao migrar ("Nos apps"); o Homer aparece como exemplo porque é o maior. O desenho final está no
[`ARQUITETURA.md`](ARQUITETURA.md); este arquivo é o registro do caminho.


## Índice

A coluna "Relação" vem das referências que as decisões fazem umas às outras: quando uma mudou ou completou outra, as
duas leem juntas. A data é a da decisão (as sem data são da revisão de 17 e 18/11). O detalhe de cada uma, com o
porquê e o que foi descartado, vem depois.

| Nº | Decisão | Área | Data | Relação |
|---|---|---|---|---|
| 1 | `App/` só com a raiz | Composição | 17–18/11 |  |
| 2 | `App/DependencyContainer/` | Composição | 17–18/11 |  |
| 3 e 4 | Sem `ScreenBuilder`: a raiz passa uma closure | Composição | 17–18/11 |  |
| 5 | Toda tela tem ViewModel | Telas | 17–18/11 |  |
| 6 | Toda ViewModel é montada em `Navigation/` | Navegação | 17–18/11 | pasta renomeada pela 16 |
| 7 | `Navigator` do CoreKit 0.1.6 | Navegação | 17–18/11 |  |
| 8 | Cada rota diz como aparece: `presentation` (CoreKit 0.1.7, `a2f8a97`) | Navegação | 17–18/11 |  |
| 9 | Telas na telemetria pela navegação | Analytics | 17–18/11 |  |
| 10 | O aviso de falha é da tela que gravou | Telas | 17–18/11 |  |
| 11 | `.dsTheme(.default)` | Visual | 17–18/11 |  |
| 12 | `DesignSystem/` e `Symbol` | Visual | 17–18/11 |  |
| 13 | Textos e localização (documentado nesta revisão; sem mudança de código) | Textos | 17–18/11 |  |
| 14 | Tudo no `Destination`, sem builder por feature | Navegação | 17–18/11 |  |
| 15 | A casca das abas mora em `Navigation/`, sem genérico | Navegação | 17–18/11 | pasta renomeada pela 16 |
| 16 | `Coordinator/` vira `Navigation/` | Navegação | 17–18/11 | renomeia a pasta das 6 e 15 |
| 17 | `Domain/`: modelos de negócio e regras, sem pacote; o `@Model` só em `Data/` | Domínio | 17–18/11 |  |
| 18 | Extensões precisam se justificar; sai o `Layout.swift` | Visual | 17–18/11 |  |
| 19 | Sem `AppClock`: o tempo entra como `now: () -> Date` | Domínio | 17–18/11 |  |
| 20 | Analytics é do CoreKit; o app guarda só os eventos | Analytics | 17–18/11 |  |
| 21 | `Data/` só com pastas: `Store/`, um arquivo por assunto, `Settings/` | Dados | 17–18/11 |  |
| 22 | `AppSettings` mora em `Services/Settings/` | Serviços | 17–18/11 |  |
| 23 | Feature de uma tela sem subpasta; `Mocks/` só com dublês | Testes | 17–18/11 |  |
| 24 | CoreKit pensado para um app qualquer, e a rede entra nele | CoreKit | 17–18/11 |  |
| 25 | Os três jeitos de um assunto: offline, online e meio a meio | Dados | 17–18/11 |  |
| 26 | Num app com login, o `Navigator` mora na raiz (CoreKit 0.1.16 e 0.1.17) | Navegação | 17–18/11 |  |
| 27 | Auditoria externa de 18/11: o que entrou e o que ficou de fora | Auditoria | 17–18/11 |  |
| 28 | O `init` da ViewModel não lê nada (segunda auditoria, 18/11) | Telas | 17–18/11 |  |
| 29 | O fluxo de uma tela segue só o seu assunto | Dados | 18/11 |  |
| 30 | O `apply` do sync fica na thread principal, medido | Dados | 18/11 |  |
| 31 | O banco abre fora do `init` do `App` | Composição | 18/11 |  |
| 32 | Um enum de conteúdo por tela, sem genérico | Telas | 18/11 |  |
| 33 | Texto que o String Catalog não enxerga | Textos | 18/11 |  |
| 34 | Regras que vieram das auditorias do Homer | Auditoria | 21/11 |  |
| 35 | O que a sexta auditoria do Homer achou que vale para qualquer app | Auditoria | 21/11 |  |
| 36 | O contador na aba é de uma ViewModel; a casca só desenha | Navegação | 22/11 |  |
| 37 | Build do Android em convention plugins, com catálogo e ktlint | Android | 25/11 |  |
| 38 | Capturas de tela com Roborazzi | Android | 25/11 |  |
| 39 | Baseline profile e macrobenchmark | Android | 25/11 |  |
| 40 | Dublês à mão, sem mock; estado de tela pelo `stateInScreen` | Android | 25/11 |  |
| 41 | O que do Now in Android fica de fora, e por quê | Android | 25/11 |  |
| 42 | Extensão que não se justifica no app também não vai para o DSKit | Visual | 25/11 |  |
| 43 | Android: a tela fixa a língua em pt-BR, sem copiar os textos das bibliotecas | Android | 25/11 |  |
| 44 | O Claude Code acerta de primeira: regras por assunto, hooks e regras de arquitetura em segundos | Claude Code | 26/11 | pastas das regras: 46 e 52 |
| 45 | Uma plataforma por sessão, com o prompt do gêmeo no fim | Processo | 27/11 | repositórios: 46 |
| 46 | Dois repositórios: `reference-app-ios` e `reference-app-android` | Processo | 27/11 |  |
| 47 | Mutação nos arquivos mudados e a skill `testes-primeiro` | Testes | 27/11 | frase do CI corrigida pela 50 |
| 48 | As regras de tamanho do SwiftLint ficam desligadas | Lint | 28/11 |  |
| 49 | Toda tela abre pela rota, e uma rota pode devolver um valor | Navegação | 29/11 | completa a 9 |
| 50 | CI no GitHub Actions, num runner self-hosted, sem envio para a loja | Processo | 29/11 | corrige a 47 |
| 51 | O `.xcodeproj` fica fora do git, menos o `Package.resolved` | Projeto | 29/11 |  |
| 52 | Documentação em camadas para o Claude Code, e caminho citado que não existe falha | Claude Code | 29/11 | completa a 44 |
| 53 | Android: faixa da minor no catálogo e o lock do Gradle | Android | 29/11 | completa a 51 |
| 54 | A baseline do SwiftLint zerada | Lint | 29/11 | completa a 48 |
| 55 | Todo texto de tela está no String Catalog | Textos | 29/11 | completa a 13 e a 33 |
| 56 | O CI não deixa processo vivo no runner | Processo | 30/11 | completa a 50 |

**Como o Claude Code fica configurado (ordem combinada):**

1. Terminar a revisão aqui.
2. `CLAUDE.md` global: só os princípios, apontando este repositório como a fonte do padrão (não mais o Homer). Desde
   20/11/2026 o detalhe mora só aqui; o global não repete nomes de tipos, arquivos, flags nem lanes.
3. Skill `novo-app-ios`: copia o último commit deste repositório (`git archive HEAD`) e não tem cópia própria; app
   novo nasce igual.
4. Cada app: `ARQUITETURA.md` igual ao do esqueleto, com o que ele tem a mais (rede, login, widget); `CLAUDE.md` só com
   as nuances dele (flags, armadilhas, decisões de produto).
5. Migrar os apps existentes, um de cada vez, com o ok do dono, ponto de volta e suítes verdes (regra do global).

Cada item cita o commit do ReferenceApp (`git show <hash>`).

## 1. `App/` só com a raiz (`b5bd2e9`)

- **Mudou:** `StoreRecoveryView` saiu de `App/` para `Features/StoreRecovery/`; `AppSettings` foi para
  `Data/Settings/`; `LaunchOptions` entrou no `+Launch`. Regra nova: "screen outside Features/" (nenhuma
  `struct …: View` em `App/` além da `RootView`).
- **Por quê:** `App/` tinha arquivos demais misturados; tela é tela mesmo sem rota.
- **Nos apps:** tirar `StoreShotFixtures` (dublês DEBUG) de `App/`; conferir o que mais há em `App/` que não é raiz.

## 2. `App/DependencyContainer/` (`6eb7006`)

- **Mudou:** os quatro arquivos do container (núcleo, `+Live`, `+Preview`, `+Launch`) numa subpasta. O doc do núcleo
  aponta o `+Launch`.
- **Descartado:** juntar as extensões num arquivo só (cada uma tem um papel e cresce sozinha); uma pasta
  "Navigation" com container e coordinator juntos (composição e navegação são coisas diferentes, e o teste de
  arquitetura trata cada uma).
- **Nos apps:** mesma subpasta (o `App/` do Homer tem 11 arquivos).

## 3 e 4. Sem `ScreenBuilder`: a raiz passa uma closure (`52944ba`, `64f7426`)

- **Mudou:** a `MainTabView<Screen>` recebe `screen: (Destination) -> Screen`; a raiz passa
  `{ Destination.resolve($0, dependencies:) }`. O tipo `ScreenBuilder` sumiu.
- **Por quê:** o dono achou confuso ter `screenBuilder`, coordinator por aba e `NavigationHost`; o tipo
  intermediário não fazia nada além de guardar o container.
- **Nos apps:** tirar `ScreenBuilder` e `MainTabNavigation.swift`; a closure desce para `PadSidebarShell` e
  `PadListDetailHost`, que ficam genéricos.

## 5. Toda tela tem ViewModel (`82e64df`)

- **Mudou:** `StoreRecoveryViewModel` (conferência do arquivo injetada como closure, mensagem
  `LocalizedStringResource`) + teste.
- **Nos apps:** conferir telas sem ViewModel (`ForceUpdate` e outras).

## 6. Toda ViewModel é montada em `Navigation/` (`13cdc73`; a pasta se chamava `Coordinator/`, ver 16)

- **Mudou:** a tela de recuperação passou a ser montada em `Navigation/` (hoje `Destination.storeRecovery()`, ver
  item 14; sem container, sem caso no enum). A regra "view builds a view model" virou "view model built outside
  Navigation/" (`XViewModel(` em qualquer lugar fora de `Navigation/`; preview em `#if DEBUG` pode).
- **Nos apps:** procurar ViewModels montadas fora de `Navigation/` (`RootView`, cascas, folhas).

## 7. `Navigator` do CoreKit 0.1.6 (`2158ca5`)

- **Mudou no CoreKit:** `Navigator<D>` (a pilha de baixo `root`, as abas, uma pilha por aba criada sob demanda,
  `open(destination)`, `open(url)`, `holdLinks(until:)`, `discardHeldLink()`, `isAtRoot`, `popToRoot`, `reset`),
  `NavigationTab`, `TabNavigationRoot(navigator)`, `SessionObserver(navigator:)`, `DeepLinkDestination`
  (`init?(url:)`), `NavigableDestination.tab` e `.replacesStack`. Testes em `NavigatorTests`.
- **Mudou no app:** `MainTabView` = `Navigator` + um `NavigationTab` por aba; `Destination` diz `tab` e
  `init?(url:)`; esquema `referenceapp://`; `DestinationTests`; a regra de componente inclui `Navigator`.
- **Por quê:** o dono achou a navegação verborrágica (um coordinator declarado por aba). Deep link é agnóstico de app:
  segurar, descartar, consumir uma vez e escolher a pilha ficam no CoreKit; a gramática da URL e os SDKs (Branch,
  Airship) ficam no app. Pensado para o cenário do Homer: pilha de entrada (login, cadastro, senha) com as abas numa
  cover por cima, e 10 seções com o menu lateral do iPad.
- **Nos apps:** trocar `TabCoordinators`, `DeepLinkStackPolicy`, `pendingDestination` e `route(url:)` por `Navigator`,
  `holdLinks`, `SessionObserver(navigator:)` e `replacesStack` (a conversa). Depois (CoreKit `3439464`) o
  `SessionObserver` saiu do CoreKit: só o Homer o usava, e o app com login sobe a capa e zera as abas no próprio laço
  da sessão (`App/SessionNavigation.swift` no Homer).
- **CoreKit-Android:** já tem `NavigationState` + `Navigator`; falta paridade de `open(url)`/`holdLinks` (e da
  `presentation`, se couber).

## 8. Cada rota diz como aparece: `presentation` (CoreKit 0.1.7, `a2f8a97`)

- **Mudou:** `NavigableDestination.presentation` (padrão `.push`); `Coordinator.navigate(to:type:)` usa a da rota
  quando não se passa `type`; o `Navigator.open` respeita. O editor é `.sheet` no app e no deep link (conferido no
  simulador).
- **Por quê:** antes o deep link empilhava o editor que o app abre como folha.
- **Nos apps:** trocar `navigate(..., type: .sheet/.fullScreenCover)` pela `presentation` de cada rota.

## 9. Telas na telemetria pela navegação (`f8d50e3`)

- **Mudou:** saíram `ScreenTracker`, a entrada no ambiente, o campo do container e todo `.screenView("…")`. O `+Live`
  chama `reportScreens(to:)`: `NavigationDiagnostics.observe { telemetry.screen($0) }`, com o `routeName`. Teste
  `ScreenReportingTests`.
- **Por quê:** boilerplate em toda tela para repetir o que a navegação já relata; tela nova esquecia de se relatar.
- **Limite:** o `NavigationDiagnostics` tem um observador só; tela sem rota não é contada.
- **Nos apps:** procurar registro manual de tela (`analytics.screen`, `page_viewed`) que a navegação já cobre; o Sentry
  do Homer já observa o `NavigationDiagnostics` (`SentryCrashReporter.swift`) → um observador que alimenta os dois.

## 10. O aviso de falha é da tela que gravou (`f2b7b26`)

- **Mudou:** o store não guarda mais `notice` nem importa DSKit: desfaz, registra e devolve `false`. A ViewModel que
  gravou põe `notice = .saveFailed` e a View tem `.dsToast($viewModel.notice)`. `delete` devolve `Bool`. A `RootView`
  perdeu o `Binding(get:set:)` montado à mão. Regra nova: "data layer imports a UI framework".
- **Por quê:** a camada de dados escolhia texto e estilo de interface, por um canal global escondido.
- **Nos apps:** procurar stores/`Data/` com DSKit, SwiftUI ou toast.

## 11. `.dsTheme(.default)` (`5fcaf83`)

- **Mudou:** `DSTheme(appName: "Reference App", primary: Color.accent)` → `.default` (dava o mesmo resultado). A chamada
  fica por causa do `.tint`.
- **Pendente (DSKit e DSKit-Android):** o campo `appName` do `DSTheme` não é lido por nenhum componente; avaliar
  remover.
- **Nos apps:** fica com o `HomerTheme` (cor própria).

## 12. `DesignSystem/` e `Symbol` (`5cb26a0`)

- **Mudou:** `Components/` virou `DesignSystem/` (`Symbol.swift`, `Notices.swift`, `Layout.swift` (removido no item 18), `Components/`).
  Todo SF Symbol por significado no `Symbol`, conferido pelo `SymbolTests`. Regras novas: literal de SF Symbol fora
  do `Symbol.swift`; pastas `Utils/`, `Helpers/`, `Extensions/` proibidas. A tabela "onde pôr" ganhou ícone, aviso,
  modificador, cálculo puro e extensão de tipo do sistema.
- **Por quê:** o dono sentiu falta de um lugar para enums e utilidades que não são View. Uma pasta `Utils/` vira
  gaveta; cada coisa mora pelo que é.
- **Nos apps:** já tem `DesignSystem/` e o enum `SFSymbol` (no `DomainKit`, com lint `no_sf_symbol_literal`). Decidir no
  porte: alinhar o nome (`Symbol` × `SFSymbol`) e o lugar (o Homer o tem num pacote por ser usado por mais de um
  módulo); levar a regra do literal para o teste de arquitetura. **Feito no Homer** (19/11): `Symbol` em
  `DesignSystem/` com nomes por significado e `SymbolTests`; o `DomainKit` já tinha entrado no app em 18/11.

## 14. Tudo no `Destination`, sem builder por feature

- **Mudou:** saíram a subpasta de navegação de então (`Coordinator/Navigation/`) e os três `XFeatureBuilder` (enums vazios com funções de uma linha que
  só repassavam o container). O `Destination` é um enum plano (`items`, `settings`, `itemEditor(itemID:)`), e o
  `resolve` monta cada tela; a tela sem rota é `Destination.storeRecovery()`. Os previews chamam
  `Destination.resolve(...)` com o container de preview.
- **Por quê:** decisão do dono: um lugar só para rotas e telas enquanto o app é pequeno.
- **Quando crescer** (umas 30 rotas, ou o `resolve` ilegível): um enum de rotas por feature com `screen(_:)` em
  `Navigation/<Feature>Navigation.swift`, um caso por feature no `Destination`. Sem tipo "builder" à
  parte: a rota monta a tela. Está no `ARQUITETURA.md` (Navegação).
- **Nos apps:** app pequeno, tudo no `Destination`; app grande (o Homer, com 10 seções), enum por feature com
  `screen(_:)` no lugar dos builders que existirem.

## 15. A casca das abas mora em `Navigation/`, sem genérico (a pasta se chamava `Coordinator/`, ver 16)

- **Mudou:** `MainTabView` saiu de `Features/MainTab/` para `Navigation/`, recebe `dependencies` e chama
  `Destination.resolve`; saíram o genérico `<Screen>` e a closure `screen` (item 3 e 4 ficam superados).
- **Por quê:** a casca é navegação, não tela (sem regra; o contador na aba vem de uma ViewModel, ver 36); morando ao lado do `Destination`, pode ter o
  container sem furar a regra "container só em `App/` e `Navigation/`", e `Features/` fica só com telas.
- **Descartado:** o container no ambiente para a casca ler (service locator).
- **Nos apps:** as cascas (abas, menu lateral do iPad, a da entrada num app com login) vão para `Navigation/` e
  recebem o container; no Homer, `PadSidebarShell` e `PadListDetailHost` também.

## 16. `Coordinator/` vira `Navigation/`

- **Mudou:** a pasta das rotas, da montagem das telas e da casca das abas se chama `Navigation/` (e `Tests/Navigation/`).
  As regras do teste de arquitetura passaram a dizer `Navigation/` (container só em `App/` e `Navigation/`; ViewModel
  montada só em `Navigation/`). Os itens anteriores já dizem o nome novo; o antigo fica só no título, para a história.
- **Por quê:** não há mais tipo "Coordinator" nosso ali (o `Coordinator` é do CoreKit; fica o `typealias
  AppCoordinator`); a pasta tem a navegação do app, e o gêmeo Android já usa `navigation/`. App grande divide em
  `Navigation/<Feature>Navigation.swift`, sem a palavra repetida.
- **Descartado:** `Routing/` (não cobre a casca das abas), `Composition/` (confunde com `App/DependencyContainer`).
- **Nos apps:** renomear `Coordinator/` para `Navigation/` e ajustar as regras do teste de arquitetura.

## 17. `Domain/`: modelos de negócio e regras, sem pacote; o `@Model` só em `Data/`

**Status:** aplicado (as duas suítes verdes: 35 testes de unidade e o de interface).

- **Decisão:**
  - O pacote `ReferenceAppRules` (SwiftPM) sai e **nunca volta**, em app nenhum: o dono não quer pacote de regras. Android:
    o módulo `rules/` vira o pacote `domain/` dentro do módulo `app`.
  - `Sources/Domain/<Assunto>/` guarda os **modelos de negócio** (`struct Item`: `Identifiable`, `Equatable`,
    `Sendable`) e as **regras** que só calculam (`ItemTitle`). Só `Foundation`; o tempo entra por parâmetro.
  - O `@Model` é o formato de guardar e fica em `Data/` (no `SchemaV<n>`), com o sufixo `Record` (`ItemRecord`). A
    conversão (`ItemRecord(item)`, `record.item`) e as escritas/buscas do assunto vão para `Data/<Assunto>/`
    (`Store+Items.swift` sai de `Features/Items/`).
  - O store recebe e entrega `Item`; o `@Model` não sai de `Data/`. A ViewModel usa o `Item`; `…Row` só quando a tela
    precisa de outro formato.
  - Um `@Model` por modelo de negócio guardado, sempre, mesmo simples (regra única, sem exceção).
  - Reuso por widget/intent/Watch: a pasta `Sources/Domain` entra nos `sources` do outro alvo no `project.yml`.
- **Garantias que o pacote dava, agora pelo teste de arquitetura:** `Domain/` só importa `Foundation`/`CryptoKit` e
  não cita store, `ModelContext`, container, telemetria, `UserDefaults`, `NotificationCenter`, `Date()`/`Date.now`;
  um `@Model` citado fora de `Data/` quebra o teste (essa regra substitui as duas antigas de "objeto do banco na View"
  e "membro da ViewModel que cita `@Model`"). Cada uma com a sua violação plantada. Os testes de regra rodam na suíte
  do app (perde-se o `swift test` no Mac; são milissegundos).
- **Por quê:** "domínio" é onde a maioria procura modelo de negócio e regra; o pacote dava cerimônia (`public`,
  `import`, `Package.swift`, segunda suíte) para pouca coisa; e com o `@Model` preso em `Data/`, "tela não toca no
  banco" vira uma regra simples. Quando entrar API, o DTO também converte para o mesmo `Item`. O Recibo Já já fazia
  isso (`BillingDocument` ↔ `DocumentRecord`).
- **Descartado:** pasta `Rules/` (o nome não cobre os modelos de negócio); manter o `@Model` como modelo da tela (as
  regras de arquitetura dependiam de ler nomes de modelo e a tela ficava presa ao SwiftData); exceção para entidade
  simples sem tipo de negócio (duas regras para lembrar).
- **App já publicado:** o nome da classe `@Model` é o da entidade no banco; não renomear sem migração. O `@Model`
  mantém o nome e o tipo de negócio ganha outro (Recibo Já: `DocumentRecord`/`BillingDocument`). Nenhuma mudança de
  schema.
- **Também nesta mudança:** sai `generateEmptyDirectories: true` do `project.yml` (é ele que fazia o XcodeGen criar
  grupo para pasta vazia, a causa do `MainTab` vazio).
- **Nos apps:** `HomerRules` (pacote) volta para dentro do app como `Domain/` (conferir antes se `DomainKit` ou
  `NetworkKit` o importam; o `DomainKit` do Homer já tem modelos de domínio e é um pacote por ser usado por vários
  módulos: decidir no porte); Android, `rules/` → `domain/`; telas que leem `@Model` passam a ler o modelo de negócio.
  **Feito no Homer iOS** (18/11): o `DomainKit` e o `HomerRules` entraram no app, em `Domain/`; não há pacote local.
  O Android do Homer ainda tem `:rules`.

## 18. Extensões precisam se justificar; sai o `Layout.swift`

- **Mudou:** `DesignSystem/Layout.swift` foi apagado. `readableWidth` não era usada; `screenBackground()` era usada uma
  vez e virou `.background(Color.background.ignoresSafeArea())` direto na lista.
- **Regra (no `ARQUITETURA.md`, "Onde mora cada tipo de regra"):** extensão ou modificador só nasce se esconde uma
  decisão que muda num lugar só, junta passos repetidos em duas telas ou mais, ou dá nome a algo não óbvio. Renomear
  uma chamada de uma linha não se justifica; nada "para quando precisar"; o que todo app precisa vai para o DSKit.
- **Por quê:** palavra do dono: "as extensions precisam se justificar".
- **Nos apps:** procurar extensões que só renomeiam uma linha ou que ninguém usa, e tirar; o modelo da skill
  `novo-app-ios` perde o `Layout.swift`.

## 19. Sem `AppClock`: o tempo entra como `now: () -> Date`

- **Mudou:** saiu `Services/Clock/AppClock.swift` e a raiz `clock` do container (era criado e ninguém lia; veio do
  modelo da skill, copiado do Minha Micro Área). A regra do teste de arquitetura fica: View, ViewModel e `Domain/` não
  leem `Date()`/`Date.now`.
- **Regra (no `ARQUITETURA.md`, "Tempo"):** a ViewModel que depende da hora recebe `now: () -> Date` pelo `init`, o
  `Destination.resolve` passa `Date.init`, o teste passa uma data fixa; regra do domínio recebe a data por parâmetro.
  Relógio observável só para tela que vira o dia aberta (Minha Micro Área); num segundo app, sobe para o CoreKit.
- **Por quê:** o que se precisa quase sempre é só testar regra que depende da hora, e uma closure resolve; é o que o
  Homer já faz (`let now: @Sendable () -> Date` no container, `now: () -> Date` nas ViewModels de chat e de post).
- **Nos apps:** Homer já segue (conferir se o `now` do container pode sair, passando `Date.init` direto); Minha Micro
  Área mantém o `AppClock` (precisa virar o dia); o modelo da skill perde o `Services/Clock/`.

## 20. Analytics é do CoreKit; o app guarda só os eventos

- **Mudou no CoreKit (iOS 0.1.8, Android 0.1.7, publicados):** a chave do usuário (`Analytics.setCollectionEnabled`,
  todos os motores de uma vez: Firebase Analytics, Crashlytics, Mixpanel; desligada antes do `start`, nada sai do
  aparelho) e o erro sem a mensagem (só domínio e código). Android: `UserSwitchSink` e
  `FirebaseMonitoring.start(context, collect, userEnabled)`. Testes novos provados por mutação nos dois.
- **Mudou no app:** saíram `Services/Telemetry/` (o `enum AppEvent`, o protocolo `TelemetryLogging` e a classe
  `FirebaseTelemetry` num arquivo só), o `TelemetrySpy` e a dependência direta do pacote do Firebase. Ficou
  `Services/Analytics/AppEvent.swift` (a lista + `AnalyticsClient.log(_ event:)`). Quem usa recebe
  `analytics: any AnalyticsClient`; o `+Live` liga tudo (`setCollectionEnabled`, `start(engines:)`,
  `reportScreens`); testes com o `RecordingAnalyticsClient`. `telemetry` virou `analytics` em toda parte (container,
  store, Ajustes, `AppSettings.analyticsEnabled`).
- **Por quê:** o dono achou o nome pouco intuitivo e escondido que era Firebase; e o app recriava o que o CoreKit já
  tinha (regra global: nunca recriar no app). Com mais de um serviço (Firebase + Mixpanel), a chave do usuário só
  funciona no lugar que conhece todos os motores.
- **Descartado:** só renomear e dividir o arquivo no app (opção A): a chave do usuário ficava presa ao Firebase, e um
  app com Mixpanel teria de lembrar de desligá-lo à mão.
- **Nos apps:** subir para o CoreKit 0.1.8 / CoreKit-Android 0.1.7; se o app tem a chave nos Ajustes ou um wrapper
  de analytics próprio, trocar pelo do CoreKit; todo app tem a chave nos Ajustes
  que desliga todos os motores de uma vez (decisão do dono, 20/11/2026): o app que ainda não a tem ganha ao migrar.

## 21. `Data/` só com pastas: `Store/`, um arquivo por assunto, `Settings/`

- **Mudou:** de 8 arquivos para 5. `ReferenceAppStore`, `Schema` e `StoreFactory` foram para `Data/Store/`; o
  `StoreStream.swift` (uma função, o `values`) entrou no `ReferenceAppStore`; o `ItemRecord+Item.swift` (8 linhas) entrou
  no `Store+Items.swift`; o `SampleData.swift` virou o `seedSamples()` do `DependencyContainer+Preview.swift`, junto do
  container de mentira. Teste do store em `Tests/Data/Store/`.
- **Regra (no `ARQUITETURA.md`, Dados):** a raiz de `Data/` tem só pastas: `Store/` (o banco) e uma pasta por assunto
  com um arquivo `Store+<Assunto>.swift` (buscas, escritas e conversão; divide-se passando de umas 300 linhas); o
  `Settings/` saiu no item 22. Dados de mentira ficam com o container de preview.
- **Por quê:** o dono achou `Data/` bagunçada; misturava o banco, um assunto, preferências e dados de debug na raiz, e
  tinha arquivos que não se justificavam sozinhos (regra do item 18).
- **Nos apps:** mesma arrumação em `Data/`; os fixtures de debug (`StoreShotFixtures` no Homer) vão para junto do
  container de preview.

## 22. `AppSettings` mora em `Services/Settings/`

- **Mudou:** `Data/Settings/AppSettings.swift` foi para `Services/Settings/AppSettings.swift`.
- **Por quê:** `Data/` são os dados do negócio (o banco, os assuntos, a conversão para o domínio); preferências do
  aparelho (`UserDefaults`) não têm schema, não viram modelo de negócio nem passam pelo fluxo do store. Ler e gravar o
  `UserDefaults` é ponte com o sistema, que é o que `Services/` guarda.
- **Descartado:** `Features/Settings/` (o `+Live` e a `RootView` também o usam), `App/` (só a raiz).
- **Nos apps:** as classes de preferências (`AppSettings` e afins) vão para `Services/Settings/`.

## 23. Feature de uma tela sem subpasta; `Mocks/` só com dublês

- **Mudou:** `Features/Settings/Settings/` virou `Features/Settings/` (igual à `StoreRecovery`), e os testes espelham.
  `Tests/Mocks/TestSupport.swift` (só o `makeSettings()`, usado por um teste) saiu: a ajuda virou `private` no
  `SettingsViewModelTests`.
- **Regra:** feature de uma tela guarda View e ViewModel direto na pasta dela; a subpasta por tela
  (`Features/<Feature>/<Tela>/`) nasce quando a feature passa a ter duas. Ajuda usada por um teste só fica `private` nele;
  `Mocks/` guarda só dublês.
- **Por quê:** achado da conferência "isto pertence a esta pasta?" pedida pelo dono depois do item 22: o nome
  repetido, as duas features de uma tela arrumadas de jeitos diferentes, e um arquivo em `Mocks/` que não era dublê.
- **Mantido:** `Services/Analytics/AppEvent.swift` (a lista de eventos não é um serviço, mas é ali que se procura
  analytics; o comentário diz que o envio é do CoreKit).
- **Nos apps:** achatar as features de uma tela; ajudas de teste soltas vão para dentro do teste que as usa.

## 24. CoreKit pensado para um app qualquer, e a rede entra nele

- **Regra (no `CLAUDE.md` do CoreKit e do CoreKit-Android, e na tabela "onde pôr"):** API pública e pontos de extensão
  se avaliam pelo que um app qualquer precisaria, não pelo que os apps de hoje usam. Nada fixo que o app deveria
  escolher (argumentos, chaves, ordem, nomes); vira parâmetro com o comportamento de hoje como padrão. Funcionalidade
  grande (níveis de assinatura, consumíveis, ofertas promocionais) entra quando o primeiro app precisa, mas o desenho
  atual não pode impedi-la. Saiu do CoreKit iOS a regra "só é público o que um app usa".
- **Rede:** o `NetworkKit` do Homer vira o `CoreKitNetwork` (iOS) e a parte genérica da rede do Homer Android vira o
  módulo `network` do CoreKit-Android, arrumados antes de entrar (pastas por assunto, nomes, comentários em inglês) e
  com toda a API pública mantida. Os Homers trocam o import só na fase de migração.
- **Avaliação do resto do CoreKit (17/11):** portas a abrir (`CollectionPolicy` configurável, vários observadores no
  `NavigationDiagnostics`, `appAccountToken` na compra, ordem dos produtos, padrão nas chaves do `ReviewGate`, CloudKit
  no `PersistentStore`), um possível defeito (período de carência da assinatura no iOS) e funcionalidades que o Homer
  vai pedir (identidade de usuário no analytics, chaves e trilha do Crashlytics, Mixpanel no Android). A validade da
  assinatura fora do `EntitlementKind` do Android não é defeito: é decisão registrada (a Play só devolve assinatura
  vigente).
- **Publicado (17/11):**
  - CoreKit iOS 0.1.9: `CoreKitNetwork` (o `NetworkKit` com os 174 testes, mais tempos limite, interceptadores e logger
    do app, cabeçalhos e URL mascarados como parâmetros). CoreKit-Android 0.1.8: módulo `network`.
  - CoreKit iOS 0.1.10 / Android 0.1.9: `CollectionPolicy` configurável, vários observadores no `NavigationDiagnostics`
    (só iOS), `appAccountToken`/`obfuscatedAccountId` na compra, ordem dos produtos, chaves padrão do `ReviewGate` (só
    iOS), CloudKit no `PersistentStore` (só iOS) e a correção do período de carência (só iOS).
  - CoreKit iOS 0.1.11 / Android 0.1.10: `setUserID`, `setCrashKey`, `addBreadcrumb` (o último id é reenviado quando os
    motores começam ou a chave volta) e o módulo `mixpanel` no Android.
  - Cada peça nova tem teste provado por mutação nas duas plataformas.
- **Na migração do Homer:** trocar `import NetworkKit` por `import CoreKitNetwork` (`NetworkServiceProtocol` →
  `NetworkServing`) e apagar `Shared/NetworkKit`; no Android, trocar as peças genéricas de `core/network` pelas do
  módulo `network` (o cabeçalho `X-Homer-No-Retry` vira `NO_RETRY_HEADER`), deixando envelopes, `HomerAuthPolicy`,
  `SessionTokenRefresher` e uploads no app; juntar Sentry e analytics com `addObserver`; usar `setUserID` no login.
- **Por quê:** o dono apontou que o CoreKit vai além do Homer; eu tinha avaliado a API da rede pelo uso do Homer.
- **Nos apps:** nada muda até a migração; depois, cada app sobe de versão e usa o que precisar.

## 25. Os três jeitos de um assunto: offline, online e meio a meio

- **Pedido do dono (17/11):** uma tela que use a rede; depois, tratar no esqueleto os três jeitos de um assunto, com o
  sync completo descrito, mas a demonstração do meio a meio só de leitura (opção A: nenhuma API pública aceita gravação
  sem conta).
- **CoreKit:**
  - iOS 0.1.12 / Android 0.1.11: os blocos de cache do Homer (`KeyedResource`, `PagedResource`, `SessionCache`,
    `SessionCaches`, `Loadable`/`LoadStatus`), com a falha do app no lugar do `DomainError` (`mapError`, `nil` =
    cancelamento).
  - iOS 0.1.13 / Android 0.1.12: `CoreKitSync` e o módulo `sync` (fila do app, `SyncEngine`, `BackgroundSync` no iOS,
    `SyncWork` no Android). O desenho segue o guia offline-first do Android e o Now in Android; no iOS a Apple não tem
    guia para servidor próprio (o CloudKit só sincroniza com o iCloud, o histórico do SwiftData exige iOS 18).
  - Ajustes de contrato antes de escrever o motor: a leitura não grava direto (o motor filtra o que tem envio esperando
    e só então o assunto grava), dados e cursor num save só, a fila é gravada pelo store do app no mesmo save do
    registro, e o Worker do Android é do app (o WorkManager cria pela classe).
  - Cada regra provada por mutação nas duas plataformas.
  - iOS 0.1.14 / Android 0.1.13: um `sync()` que entrava numa rodada só de envio (`pushPending`) voltava sem ler;
    achado na revisão final, corrigido com teste que falhava antes.
- **No esqueleto:** abas Feriados (online) e Bancos (meio a meio, só leitura), `SchemaV2` com `BankRecord`,
  `SyncStateRecord` e `PendingChangeRecord` (acréscimo ao plano: a fila sobre o SwiftData, com teste em disco, mesmo
  sem os Bancos enfileirarem, para não precisar de um V3 depois), `ServerFailure`, `SampleNetwork`, `--offline`, o
  segundo plano com as duas chaves no `project.yml`, duas regras novas no teste de arquitetura.
- **Por quê:** todo app novo nasce do esqueleto; um app com servidor encontra pronto o jeito certo do assunto dele.
- **Risco aceito:** o envio do sync só roda contra dublês até o primeiro app com backend.
- **Nos apps:** Homer troca os blocos dele pelos do CoreKit na migração (o `DomainError.map` vira o `mapError`, e o
  `endingSessionOnAuthFailure` fica no app). Nenhum app usa o sync ainda.

## 26. Num app com login, o `Navigator` mora na raiz (CoreKit 0.1.16 e 0.1.17)

- **Erro que levou a isto (18/11):** na migração do Homer, o `Navigator` foi para a `MainTabView`, como no esqueleto,
  que não tem login. O dono perguntou como ficavam as telas antes do login sem ele: a raiz tinha um `Coordinator` à
  parte para a entrada, e o link de aba passava da raiz para a casca pelo `pendingDestination`. O `SessionObserver
  (navigator:)` do CoreKit já esperava o `Navigator` na raiz.
- **Regra:** um `Navigator` só, no ponto mais alto que vive o app inteiro. Sem login, a `MainTabView`; com login, a
  raiz (`navigator.root` é a pilha da entrada, a capa das abas o herda pelo ambiente). Ver "Onde o `Navigator` mora" no
  `ARQUITETURA.md`.
- **CoreKit 0.1.16, decidido pelo dono na mesma migração:** `NavigableDestination.opensOnSelectedTab` (a tela do lado
  do perfil, que toda aba alcança, abre na aba selecionada, não sob a capa) e o push depois de trocar de aba esperando
  o turno seguinte. Testes provados por mutação em `NavigatorTests`.
- **CoreKit 0.1.17:** com o `Navigator` na raiz, o link do início a frio empilha antes de a aba existir, e o
  `NavigationHost` com `.hidesOnPush` mostrava a barra de abas sobre a tela empilhada. A barra agora começa no estado
  da pilha (`TabBarRule`). Visto no simulador do Homer, corrigido e conferido de novo.
- **Antes de mudar comportamento no CoreKit ou no DSKit** (API nova, momento ou lugar em que algo acontece, padrão),
  pergunta-se ao dono, mesmo no meio de um plano aprovado: foi o outro erro desta rodada.
- **Nos apps:** app com login põe o `Navigator` na raiz e apaga entregas manuais de rota entre a raiz e a casca.
- **CoreKit-Android:** sem gêmeo ainda (o `Navigator` de lá não tem `open` por aba dona).

## 13. Textos e localização (documentado nesta revisão; sem mudança de código)

- **Regra (recomendada ao dono; ele pediu para documentar tudo, vetar se não concordar):** o String Catalog é o
  centralizador. Texto fixo literal na View; texto que depende de decisão como `LocalizedStringResource` na ViewModel;
  repetido em duas telas em `DesignSystem/`; plural no catalog. Sem enum de strings escrito à mão.
- **Descartado:** enum de strings para o app inteiro (afasta o texto da tela, sem garantia nova). Em aberto: strings
  tipadas geradas do catalog (Xcode 26), só se houver vários idiomas.
- **Global corrigido:** o `CLAUDE.md` global dizia "Regras e textos na ViewModel" sem exceção; hoje diz "Texto fixo é
  literal na View".
- **Nos apps:** usa `<Feature>Copy` (um enum de frases por feature). Decidir no porte se fica ou vira literal + catalog.
  O Homer já documenta a armadilha de que o `xcodebuild` não sincroniza o catalog.

## 27. Auditoria externa de 18/11: o que entrou e o que ficou de fora

Uma auditoria por leitura (sem build) apontou bugs e custos do molde. Conferido no código, item por item:

- **Entrou:**
  - O editor com um id que não existe mais (link para item apagado, ou apagado com a folha aberta) diz "Item não
    encontrado" e nunca salva; antes, o `save()` caía no `createItem` e recriava o item como novo.
  - O store cobra o `ItemTitle.isValid` no `createItem` e no `update`: todo caminho de escrita passa por ali, não só a
    tela.
  - Uma mudança da fila com um tipo que esta versão não conhece vai ao motor como recusada (segura as mudanças
    seguintes do registro e aparece no `rejectedCount`), nunca como `upsert`, que ressuscitaria um registro apagado.
  - O `onDelete` da lista pega os ids antes do laço: cada `delete` troca `items`, e o índice seguinte apontaria para
    outra linha.
  - O `ServerFailure` (o erro que a tela vê) foi para `Domain/Server/`; o `map`, que importa o `CoreKitNetwork`, fica
    em `Data/Network/ServerFailure+Map.swift`. `DesignSystem/` deixa de depender de `Data/`.
  - A fase de build que manda os dSYMs ao Crashlytics (a mesma do Recibo Já), só em Release.
  - As flags de launch ficam só no `CLAUDE.md` (o README aponta para lá), com o `--analytics-debug` explicado: quem o
    lê é o CoreKit, não o app.
- **Recusado pelo dono:** a caixa `ObservableObject` no CoreKit para a ViewModel nascer uma vez só via `@StateObject`.
  O `State(wrappedValue:)` avalia o `@autoclosure` a cada `init` da View e descarta a ViewModel nova; o custo é o
  `init` dela (o primeiro quadro lido do banco). Revisto na decisão 28: o `init` deixou de ler.
- **Ficou de fora:** `.timedOut` continua `.offline` (para quem usa, "sem conexão" é a frase certa); o teste de
  arquitetura continua em regex (pega deslizes, não prova); os limites de escala (`revision` global, revisto na decisão
  29; `apply` na thread
  principal, migração pesada no `init` do App) e o critério para quebrar o store por assunto ficam para quando um app
  chegar perto deles.
- **Nos apps:** conferir em cada editor o que acontece com um id que sumiu; a fase de dSYM no `project.yml` de cada app
  com Crashlytics; nenhum `?? .upsert` (ou padrão parecido) lendo a fila do sync; o erro que a tela vê em `Domain/`.

## 28. O `init` da ViewModel não lê nada (segunda auditoria, 18/11)

- **O problema:** o `@autoclosure` das Views não adiava nada; o `State(wrappedValue:)` recebia a ViewModel pronta. A
  cada redesenho do pai, uma ViewModel nova era montada, o `init` lia o banco (`store.items()`, Bancos com filtro e
  ordenação) e o SwiftUI a jogava fora. Pior: a leitura acontecia no `body` do pai, e o SwiftData registrava o pai como
  observador de cada `@Model` lido; editar um item redesenhava o pai, que remontava a filha, que lia de novo.
- **A escolha do dono (opção B da auditoria):** o `init` só guarda as dependências; o estado começa em "ainda não li"
  (`items: [Item]?`, `Content.notRead` em Bancos e Feriados), desenhado como nada, e o primeiro valor chega pelo
  `observe()` no quadro seguinte. Bancos e Feriados ganham um caso próprio para o spinner do "baixando" e o esqueleto
  não piscarem a cada abertura. Sai o `@autoclosure` de todas as Views.
- **Recusadas:** a caixa preguiçosa, com `ObservableObject` no CoreKit (decisão 27) ou sem ele (uma classe comum em
  `@State` montando a ViewModel no primeiro `body`): um conceito a mais no molde, para poupar um quadro que, com
  banco local, cai no começo da animação do push. A ViewModel opcional no `@State` (a mesma piscada, e a View lidando
  com `nil`) e manter como estava (o custo cresce com os dados).
- **Garantia:** os testes das três ViewModels conferem que nada foi lido antes do `observe()` (o estado é `nil` ou
  `.notRead` com o banco ou o cache cheio) e que o valor chega com ele. A regra não vai ao teste de arquitetura: a
  regex não sabe onde o `init` termina.
- **Nos apps:** toda ViewModel que lê no `init` (banco, cache, `untrackedSnapshot`) passa a ler só no `observe()`, com
  o caso "ainda não li" na tela; sai o `@autoclosure` das Views. No Homer, a leitura do `untrackedSnapshot` no `init`
  não criava observação, mas a regra é uma só.

## 29. O fluxo de uma tela segue só o seu assunto (18/11)

- **O problema:** um `revision` só, somado em todo `save()`, fazia cada fluxo aberto rodar a leitura de novo a cada
  gravação de qualquer assunto. A tela não redesenhava (o fluxo descarta repetidos), mas a busca rodava. As raízes das
  abas ficam vivas, então os fluxos delas seguem abertos fora da tela. **Medido antes da mudança** (300 bancos, 50
  itens): cada item criado relia os 300 bancos (10 itens, 10 leituras de Bancos inúteis), e um sync de Bancos relia a
  lista de itens.
- **A escolha do dono (contador por tipo, automático):** o `save()` olha o que o `context` vai gravar
  (`insertedModelsArray`, `changedModelsArray`, `deletedModelsArray`) e sobe um contador observável por tipo de
  `@Model`. Cada assunto declara os tipos que a tela dele lê, ao lado das escritas (`StoreSubject.items` em
  `Store+Items.swift`), e a ViewModel pede `store.values(of: .items) { … }`. Depois da mudança, o mesmo teste mede
  zero leituras cruzadas (`aSaveWakesOnlyTheStreamsOfWhatItWrote`).
- **Recusada:** o contador por assunto à mão (`save(touching: .items)`): uma gravação que esquece de dizer o assunto
  deixa uma tela sem redesenhar, calada, o erro "não redesenha" já descartado (17/11).
- **Tentado e descartado antes (17/11):** a ViewModel lendo o store em propriedades calculadas, sem fluxo. Não reduziu
  código e criou erros de "não redesenha".
- **As proteções:** quem grava não declara nada, então não há gravação esquecida. O risco que sobra é um assunto não
  listar um tipo que a leitura usa: o teste do store grava cada tipo listado (inserir, mudar, apagar) e confere que o
  fluxo acorda, e que um tipo de fora (o estado do sync) não o acorda. O `values { … }` sem assunto continua seguindo
  toda gravação (o `revision`): errar para o lado de reler demais, nunca de não redesenhar.
- **Limite conhecido:** a apagada em lote (`context.delete(model:where:)`) não passa pelo `deletedModelsArray`; o app
  apaga registro por registro. Quem usar a apagada em lote soma o contador à mão, com teste.
- **Nos apps com SwiftData** (Recibo Já, Canetto): um `StoreSubject` por assunto, cada tela de lista com
  `values(of:)` e o teste do assunto. O Homer não tem banco: cada assunto já tem o próprio cache.

## 30. O `apply` do sync fica na thread principal, medido (18/11)

- **O relatório de 18/11** apontou que o motor do CoreKit roda o `apply` na thread principal, síncrono, e propôs
  tornar o `apply` `async` no `SyncSubject` (CoreKit 0.2) para um dia movê-lo a um `ModelActor`.
- **Medido** (simulador, banco em memória; num aparelho e com disco, mais lento): 300 bancos, 27 ms no primeiro sync;
  5 mil, 231 ms; 20 mil, 953 ms. O sync **sem novidade** custava o mesmo que o com mudança (241 ms com 5 mil), porque
  o `applyBanks` reescrevia todo campo, e a atribuição marca o registro mudado mesmo com o valor igual.
- **O que entrou:** o `apply` atribui só o que mudou. O sync sem novidade caiu para ~50 ms com 5 mil (4 a 4,5 vezes
  menos) e deixou de acordar a tela de Bancos (o contador do assunto não sobe). Um teste fixo
  (`Store+BanksPerformanceTests`, 5 mil bancos) segura o limite: 1 s no primeiro sync, 250 ms no sem novidade.
- **O que ficou para depois:** o `apply` `async` no CoreKit e o escritor em `ModelActor`. Nenhum assunto de hoje passa
  de alguns centésimos de segundo (Bancos tem ~300). O primeiro assunto que esperar milhares de registros faz as duas
  coisas antes de nascer, com a releitura das mudanças pendentes dentro da própria transação (a janela de corrida com
  o `pendingWins` que o relatório descreveu).
- **Nos apps:** todo `apply` (ou escrita em lote) atribui só o campo que mudou.

## 31. O banco abre fora do `init` do `App` (18/11)

- **O problema** (relatório de 18/11): o banco abria síncrono no `init` do `App`, antes do primeiro quadro. Uma
  migração lenta (um estágio `.custom` que transforma dados, um banco grande num aparelho lento) passaria do tempo que
  o sistema dá para o app abrir, e o sistema o mataria antes de o `PersistentStore.open` devolver `.degraded`: a tela de
  recuperação nunca apareceria, e a abertura seguinte repetiria a migração e a morte. Hoje nenhum app tem migração
  `.custom` (o Canetto só a cita num comentário); a mudança vem antes da primeira.
- **O desenho:** `AppLaunch` ganha `.opening`. O `AppLauncher` (em `+Launch`, observável) é montado no `init` do `App`
  e faz em ordem: o analytics, síncrono, antes do banco; o `BackgroundSync.register`, síncrono, porque o sistema recusa
  um registro depois que o app terminou de abrir, com uma rodada que espera o container (`container()`) e termina como
  falha se o banco não abriu; e a abertura numa `Task.detached`, uma vez por processo. O container nasce na thread
  principal, sobre o `ModelContainer` aberto (`live(modelContainer:settings:options:)`). A `RootView` mostra a tela
  `StoreOpening` (a cor da tela de lançamento; "Preparando seus dados…" depois de 1 s) e guarda o deep link que chegar,
  que a `MainTabView` abre quando aparece. `--uitests` e os testes continuam síncronos (o lançador já nasce `.ready`).
  `--slow-store-open` (Debug) segura a abertura 3 s.
- **Testes:** as transições (`opening → ready`, `opening → degraded`), uma abertura só com duas chamadas, a espera do
  container (e o `nil` quando o banco não abriu), o link guardado entregue uma vez, e a tela que só mostra a mensagem
  depois do atraso.
- **Ficou de fora:** o teste do segundo plano antes do primeiro desbloqueio (item 3.3 do relatório), que só um
  aparelho físico responde: reiniciar, disparar a rodada antes de desbloquear e ver se a abertura cai em `.degraded`.
- **Nos apps com banco** (Recibo Já, Canetto): o mesmo `AppLauncher` antes da primeira migração `.custom`. Se dois
  apps o repetirem igual, ele sobe para o CoreKitPersistence.

## 32. Um enum de conteúdo por tela, sem genérico (18/11)

- **A pergunta** (revisão do dono): Bancos e Feriados têm cada um um `enum Content`; um genérico (`ScreenContent<Value>`
  com `notRead`, `loading`, `failed`, `empty`, `loaded`) não evitaria a repetição?
- **Ficou um enum por tela.** Os casos são decisões da tela e não coincidem: Bancos distingue `needsConnection` (nunca
  baixou e está sem rede) de `unavailable(ServerFailure)` e tem `noMatch` (a busca não achou) no lugar de `empty`. No
  genérico, isso viraria `failed(.offline)` e `empty`, e a View passaria a escolher o texto olhando a falha e a busca:
  decisão saindo da ViewModel, onde é testada. No Homer, das 23 telas com esse enum, menos da metade é só carregando,
  carregado, vazio e falha (`locationDenied`, `mine`, `welcome`, `empty(term:)`…): o genérico deixaria dois jeitos de
  escrever o estado da tela.
- **O que já é genérico:** o valor com o status de carga e a falha (`Loadable` do CoreKit). O `Content` é a projeção dele
  para a tela, de 5 a 8 linhas, com nomes que dizem o que ela mostra e um `switch` na View que obriga a desenhar cada
  caso.

## 33. Texto que o String Catalog não enxerga (18/11)

- **O achado** (Homer, build do catalog no Xcode): o build apagou do catalog 9 frases que ainda apareciam no app,
  todas de dois formatos. `toast = error == .offline ? "Sem conexão com a internet." : "Não foi possível apagar a
  mensagem."`, com `toast` opcional: o compilador extrai só o primeiro ramo (conferido nos `.stringsdata` de cada
  arquivo). `(status, tone) = switch … { case .denied: ("Negado", .bad) }`: o literal dentro da tupla não sai.
- **Por que passa despercebido:** o literal vira `LocalizedStringResource` quando o app roda, e com o pt-BR como único
  idioma a chave é o próprio texto, então a tela não muda. O prejuízo vem depois: o catalog deixa de listar todas as
  frases, e uma tradução ou revisão de texto feita por ele perde essas sem aviso.
- **Regra:** o texto passa por uma constante com tipo (`let message: LocalizedStringResource = …`, depois
  `toast = message`) ou por um `switch` só dele; o ternário no `return` de uma função que devolve
  `LocalizedStringResource` (os avisos de `Notices.swift`) já funciona. Teste de arquitetura com violação plantada;
  a regra lê o arquivo inteiro porque o ternário costuma ocupar três linhas.
- **Só iOS:** no Android o texto é `R.string.*` (`StringRes`), sem extração.
- **Nos apps:** rodar a regra; cada ponto vira a constante com tipo; compilar no Xcode duas vezes (o catalog é gravado
  segundos depois do fim do build) e conferir que nenhuma frase em uso saiu. Homer: feito (13 pontos em 12
  ViewModels).

## 34. Regras que vieram das auditorias do Homer (21/11)

- **O achado:** a quinta auditoria do Homer, que leu o app inteiro, achou classes de erro que valem para qualquer app
  e que o reference não barrava. O "Tentar de novo" de quatro telas chamava `refresh()`/`retryHistory()` sem trava, e a
  regra só olhava `retry()`. Plurais saíam com "1 …" num ramo, e textos eram colados com `+`. Componentes chamavam a
  Fototeca e guardavam o aviso num `@State`, e a View montava player e gravador. Esqueletos do Release desenhavam fotos
  de um site externo. O id e a foto do usuário iam ao Sentry e ao OpenTelemetry. E os testes de "dois toques" seguravam
  o pedido com 50 ms.
- **Mudou:** essas regras estão no texto (Telas, Textos 4, 5 e 7, Analytics, Toque duplo, Testes) e no teste de
  arquitetura, cada uma com violação plantada e forma permitida. Também mudou o código do reference:
  - o `refresh()` de Feriados e Bancos entrou no voo, e o `retry()` só o chama (antes o puxar para atualizar ia sem
    trava);
  - as duas telas ganharam o teste "dois toques" com portão;
  - o `NetworkServingMock` cancela como a rede;
  - as três esperas por `Task.yield()` viraram `waitUntil`/`holdsThroughout`.
- **Ficou só no Homer:** "abrir uma tela empurrada
  lê do zero" (decisão do dono para o Homer; o reference reabre com o guardado, decisão 28).
- **Feito (21/11, ok do dono):** `waitUntil` e `holdsThroughout`, que moravam copiados nos testes do reference e do
  Homer, entraram no CoreKitTesting 0.1.23; os dois apps apagaram a cópia.
- **Nos apps:** rodar o teste de arquitetura e corrigir cada ponto. Homer: feito em 21/11. Os outros apps (ReciboJá,
  Canetto, MagicPick), na próxima vez que alguém mexer neles. Minha Micro Área: feito na migração de 22/11.

## 35. O que a sexta auditoria do Homer achou que vale para qualquer app (21/11)

- **O achado:** a sexta auditoria do Homer achou três classes de erro que não são do Homer.
  - **A sessão expirada:** umas 15 telas desenhavam o erro de leitura por um instante, até o logout levar à entrada. O filtro estava em poucas ViewModels, e quatro testes fixavam o erro.
  - **A carga no laço:** a Integração pedia o histórico a cada valor do fluxo. Como o bloco pede de novo no `.failed`, a falha virava um laço de requisições com a tela aberta.
  - **O ícone sem desenho:** o botão de tocar a mensagem de voz usava `Image(Symbol.play)` e não mostrava ícone.
- **Mudou:**
  - **Sessão expirada não aparece na tela**, com o filtro num ponto só, o `mapError` dos blocos de cache. Está em "Sessão (app com conta)". O reference não tem login, mas é a referência de quem tem: o dono pediu que o cenário esteja no texto (21/11).
  - **A carga se pede uma vez, antes do `for await`.** Está em "Os três jeitos" e no `ScreenFlightAndWaitTests` (`noFlowAsksToLoadOnEveryValue`).
  - **Um `Symbol` nunca vai a `Image(_:)` nem a `image:`.** Está em "Ícones" e no teste de arquitetura.
  - As duas regras de código entram com violação plantada e forma permitida. Nenhuma tem ocorrência no reference hoje.
- **Nos apps:**
  - **Apps com login:** pôr o filtro no `mapError` e inverter os testes que fixam o erro de sessão. Homer: feito em 21/11 (`DomainError.screenFailure`).
  - **Todos os apps:** levar as duas regras ao teste de arquitetura e corrigir o que aparecer. Homer: as duas entraram em 21/11; para a da carga no laço, o histórico da Integração passou a ser pedido pelo repositório quando a configuração chega. Os outros apps, na próxima vez que alguém mexer neles.

## 36. O contador na aba é de uma ViewModel; a casca só desenha (22/11)

- **O achado:** o Minha Micro Área mostra contadores nas abas Hoje e Pendências (as casas para hoje, as pendências
  atrasadas ou de hoje). A regra 15 dizia que a casca não tem ViewModel nem regra, e o esqueleto não tinha o caso.
- **Mudou:** o contador é regra, então mora numa ViewModel, a `TabBadgesViewModel` (`Features/TabBadges/`), montada
  pelo `Destination.tabBadges(dependencies:)`. A casca a guarda em `@State`, segue o fluxo dela num `.task` e só
  desenha (`.badge(...)`). O esqueleto ganhou o exemplo (a aba Itens conta os itens) e o teste dela, e o teste de
  arquitetura barra a casca que lê o store ou um fluxo.
- **Por quê:** a regra de contar (o que entra, o que é zero) precisa de teste, e a casca não tem como ser testada;
  numa ViewModel ela segue a forma de toda tela (o `init` não lê nada, o fluxo vem pelo assunto).
- **Descartado:** a casca lendo o store direto (regra sem teste, e a casca deixaria de ser só navegação); uma exceção
  só no Minha Micro Área (o próximo app com contador repetiria a discussão); tirar os contadores.
- **Nos apps:** app com contador na aba leva a regra para a `TabBadgesViewModel`. Minha Micro Área: feito na migração
  para o padrão (22/11; o `MainTabViewModel` virou ela). Os outros apps não têm contador.

## 37. Build do Android em convention plugins, com catálogo e ktlint (25/11)

- **O achado:** cada app Android repetia `compileSdk`, `jvmToolchain`, `compileOptions`, lint e o ktlint (um script
  Groovy aplicado com `apply(from = …)`); o DSKit-Android faz o mesmo em `buildSrc`, que invalida o build inteiro a
  cada mudança; um módulo novo (`:rules` do Homer, `:core` do Canetto, o `:benchmarks`) copiava blocos. A proposta Now
  in Android (`~/homer-android-porte/PROPOSTA-NIA.md`, itens 1, 2, 8, 9, 10 e 11) foi aprovada pelo dono em 25/11.
- **Mudou:** o esqueleto Android (`Android/`) nasce com `build-logic/convention` (`includeBuild` no `settings`), um
  convention plugin por assunto (`referenceapp.android.application`, `.android.library`, `.android.test`,
  `.jvm.library`, `.compose`, `.hilt`, `.ktlint`, `.lint`, e na etapa B `.roborazzi` e `.baselineprofile`), todos com o
  id no catálogo (`gradle/libs.versions.toml`), que é a única fonte de versão, também do `build-logic`. O
  `build.gradle.kts` de um módulo só aplica plugins e declara o que é dele. O ktlint fica (o plugin `.ktlint` faz o que
  o script fazia, com entradas e saídas declaradas); o Android Lint roda com avisos como erro, `checkDependencies` e
  SARIF. O `BuildFilesTest` barra configuração de build fora do plugin, `buildSrc/` e versão fora do catálogo, cada
  regra com a sua violação plantada.
- **Por quê:** um lugar só para o que todo módulo divide, como no NiA; o `buildSrc` invalida tudo e não é o
  recomendado; o script Groovy não tem tipo nem teste.
- **Descartado:** `buildSrc`; plugin por `apply(from = …)`; **Detekt** (o NiA não usa, e o que ele acrescentaria já é
  ktlint, lint ou regra do teste de arquitetura, que falha com arquivo e linha); **Spotless** (só traria o cabeçalho de
  licença, que repositório privado não tem, e formatar `.kts`/`.xml`; pode entrar se o dono quiser `.xml` formatado);
  os plugins no CoreKit-Android desde já (decisão do dono: `build-logic/` em cada app, como o NiA).
- **Nos apps:** Homer, ReciboJá, Canetto e Pertim trocam o `ktlint.gradle` e os blocos repetidos pelos plugins, com o
  grafo de dependências, o manifesto mesclado e o `BuildConfig` iguais antes e depois. O DSKit-Android troca o
  `buildSrc` pelo catálogo só com o ok do dono (mudança na lib): feito na 0.1.16.

## 38. Capturas de tela com Roborazzi (25/11)

- **O achado:** o Homer não tem suíte de UI e tem só três testes de Compose; as rodadas cegas acharam erros de layout
  com fonte grande e tema escuro que uma captura pega antes; a regra de captura do DSKit-Android para no componente, e
  a tela composta não tinha nada.
- **Mudou:** o plugin `referenceapp.roborazzi` (Roborazzi 1.76.0, o mesmo do DSKit-Android) e o ajudante
  `support/Screenshots.kt`, cópia mínima do do DSKit (que não era publicado; desde o DSKit-Android 0.1.16 o app usa o
  módulo `screenshot-testing`, com `DSScreenshotTest` e `captureDSScreen`, e a cópia saiu). Toda `XScreen` de `feature/`
  tem uma `XScreenScreenshotTest` no espelho, com um `@Test` por estado de exemplo (`XSamples`), cada um em claro,
  escuro e fonte a 200 %, com o ATF falhando em erro em cada modo. No esqueleto: 7 telas, 22 estados, 66 PNG em
  `app/screenshots/` (meia escala, 1,2 MB). Gravar e conferir no Mac (`recordRoborazziDebug`/`verifyRoborazziDebug`); o
  `testDebugUnitTest` comum não compara pixel, mas roda o ATF. A regra "tela sem captura" entrou no `ArchitectureTest`,
  com a lista `PENDING_SCREENSHOTS` que só diminui (vazia no esqueleto).
- **O que as capturas acharam no esqueleto:** o ATF não achou erro nas sete telas (o controle positivo, um alvo de
  12 dp sem rótulo, falha como deve). As imagens acharam três coisas que o ATF não vê:
  - a tela de abertura desenhava o indicador do DSKit na cor primária sobre o fundo primário, e ele sumia; agora usa
    a cor do texto pelo `LocalDSLoadingIndicator` (o `.tint(.white)` do iOS);
  - a linha de estado de Bancos dizia "Atualizado 3 hours ago" num aparelho em inglês (o `DateUtils` segue a língua
    do aparelho, e o app é só pt-BR); agora o `RelativeDateTimeFormatter` do ICU fixo em pt-BR diz "há 3 horas";
  - com fonte a 200 %, o título "Feriados de 2026" vira "Feriados de 2…" e perde o ano (o título da barra do
    DSKit-Android tinha uma linha só). Corrigido no DSKit-Android 0.1.16: com a fonte aumentada, o título quebra em
    até duas linhas e a barra cresce (as quatro capturas `HolidaysScreen_*_font200` mostram o ano).
- **Descartado:** gravar no CI do Linux como o NiA (sem CI, e o Linux desenha a fonte diferente do Mac, a mesma razão
  do DSKit); o Paparazzi (o DSKit e o NiA usam Roborazzi); capturar telefone, dobrável e tablet como o NiA (os apps são
  de telefone); os modos da direita para a esquerda e alto contraste do DSKit (o app é só pt-BR; o alto contraste é do
  componente, e o DSKit já o captura).
- **Nos apps:** plugin, ajudante e uma captura por tela. Homer começa pelas telas mais visitadas e pelas que as rodadas
  cegas quebraram, e o resto entra em `PENDING_SCREENSHOTS`. As telas reaproveitam os dados dos previews. Tela com
  mapa, player ou SDK de chat precisa de um corte (um retângulo no lugar).

## 39. Baseline profile e macrobenchmark (25/11)

- **O achado:** o guia do Android marca "Baseline Profiles e Startup Profiles" e "Macrobenchmark" como **Strongly
  recommended**; o Homer mostrou trocas de aba lentas; o perfil vale desde a primeira abertura depois de instalar ou
  atualizar, quando ainda não há perfil de nuvem da Play. Nenhum app do dono tinha perfil gerado (o Pertim tem um
  escrito à mão, com curingas).
- **Mudou:** o plugin `referenceapp.baselineprofile` (androidx.baselineprofile 1.5.0, que aceitou o AGP 9.4.1) e o
  módulo `:benchmarks` (`com.android.test`, `targetProjectPath = ":app"`, aparelho conectado). No app: o
  `profileinstaller`, `automaticGenerationDuringBuild = false` e `dexLayoutOptimization = true` (o startup profile).
  As variantes do plugin (`nonMinifiedRelease`, `benchmarkRelease`) copiam o release, não são depuráveis, são
  `profileable` e ganham `applicationIdSuffix = ".benchmark"` (posto no `finalizeDsl`, depois de o plugin criar os
  tipos; num `configureEach` a cópia do release apagava o sufixo). Geradores: a abertura
  (`includeInStartupProfile = true`) e um por aba do `TopLevelDestination` (Itens, Feriados, Bancos, Ajustes).
  Medições: `StartupBenchmark` (abertura a frio em `None`, `Partial(Disable)`, `Partial(Require)` e `Full`) e
  `TabSwitchBenchmark` (`FrameTimingMetric` na primeira troca para cada aba, num processo novo). O perfil gerado fica
  no git em `app/src/release/generated/baselineProfiles/` (`baseline-prof.txt` com 23.779 regras, 1.082 do pacote do
  app; `startup-prof.txt` com 16.269), e o APK de release leva `assets/dexopt/baseline.prof` (9.437 bytes antes, só o
  das bibliotecas; 11.984 depois). A regra "versão de loja
  sem perfil" entrou no `BuildFilesTest`.
- **Medido** no Moto G15 do dono (Android 15, API 35, build `VVTAS35.51-158-2`), 25/11/2026, 10 iterações por modo,
  variante `benchmarkRelease`, com rede real e banco vazio:

  | Abertura a frio (TTID, ms) | mínimo | mediana | máximo |
  |---|---|---|---|
  | `None` (sem compilação) | 818 | 843 | 861 |
  | `Partial(Disable)` (sem perfil, compilado por uma volta de aquecimento) | 787 | 811 | 821 |
  | `Partial(Require)` (com o perfil: o do app e o das bibliotecas, o que a loja instala) | 602 | **624** | 807 |
  | `Full` (tudo compilado) | 674 | 692 | 722 |

  | Troca de aba (Feriados, Bancos, Ajustes, Itens), quadros | P50 | P90 | P95 | P99 |
  |---|---|---|---|---|
  | CPU por quadro, sem perfil (`None`), ms | 6,0 | 13,5 | 22,4 | 124,9 |
  | CPU por quadro, com perfil (`Partial(Require)`), ms | 4,9 | 8,2 | 9,8 | 40,0 |
  | atraso do quadro, sem perfil, ms | −2,5 | 7,6 | 36,8 | 128,6 |
  | atraso do quadro, com perfil, ms | −4,0 | 3,2 | 6,0 | 42,0 |

  Leitura: o perfil tira cerca de 26 % da abertura (843 → 624 ms na mediana). É o ganho do perfil inteiro, o gerado
  aqui mais o das bibliotecas (o Compose traz o seu), que vão juntos no `baseline.prof`; o ganho só do gerado não foi
  medido (seria rodar o `Require` sem os dois arquivos). O perfil fica abaixo do `Full`, porque o
  startup profile ordena o DEX e o `Full` carrega mais código compilado. Na troca de aba, os quadros lentos caem de
  verdade (P95 de 36,8 ms para 6,0 ms de atraso; P99 de 128,6 para 42,0). O TTFD não foi medido: o app não chama
  `reportFullyDrawn`. Os números são do esqueleto (pequeno); o ganho num app de verdade se mede nele.
- **Descartado:** perfil escrito à mão com curingas (o do Pertim), que compila o pacote inteiro em vez dos caminhos
  usados; geração no CI ou num emulador gerenciado (sem CI, e o dono testa no Moto G15); `StartupMode.COLD` na troca
  de aba (o macrobenchmark mata o processo depois do `setupBlock`, e a medida não achava a barra; o processo novo vem
  do `killProcess()` no setup).
- **Nos apps:** plugin, `:benchmarks` com um gerador por aba, perfil gerado no aparelho e commitado antes de cada
  versão de loja, e a medição antes e depois com os números aqui. Homer: a variante `benchmark` tem de conferir o
  laço do `BuildConfig` (`buildTypes.forEach`) e o `google-services.json` com o pacote `.benchmark`, e os caminhos
  pedem uma conta de teste passada por argumento de instrumentação, nunca no repositório. ReciboJá, Canetto e Pertim:
  sem login, só a abertura e as abas; o Pertim troca o perfil à mão pelo gerado.

## 40. Dublês à mão, sem mock; estado de tela pelo `stateInScreen` (25/11)

- **O achado:** a proposta comparou o NiA (itens 5 e 6) com o Homer e o esqueleto: os dois já seguiam o guia.
  - **Dublês:** o NiA tem um `Test…Repository` por interface de repositório e nenhuma biblioteca de mock ("Prefer fakes
    to mocks", Strongly recommended). O padrão tem "interface só onde há troca real" e testa a classe real com dublês
    na fronteira (rede, banco, aparelho): `Fake…` e `Memory…` à mão em `support/`, o `Gate` para o teste de dois
    toques, `MainDispatcherRule` e `RecordingAnalyticsSink` do `corekit-testing`.
  - **Estado de tela:** o `stateInScreen` do CoreKit-Android é o `stateIn(scope, WhileSubscribed(5_000), initial)` do
    guia, com nome; o `XUiState` é um `data class` com o que é exclusivo numa `sealed interface XContent` dentro, e o
    que convive (aviso, "tentando de novo") como campo.
- **Mudou:** nada no desenho; as regras ficaram escritas (`ARQUITETURA.md`, Telas e Testes) e travadas no
  `ArchitectureTest`: mock num teste, teste que dorme, `stateIn` direto em `feature/`, `SharingStarted.Eagerly`/
  `Lazily`, `MutableStateFlow` exposto por ViewModel, cada uma com a violação plantada.
- **Por quê não uma interface por repositório:** o guia pede fake, não interface em todo lugar; a interface só para o
  teste dobraria os tipos e esconderia da tela a classe que ela usa. O dublê fica onde o app conversa com o mundo.
- **Descartado:** o `core:data-test` com `@TestInstallIn` do NiA (serve a teste instrumentado com Hilt, que o padrão
  não tem); o `sealed interface` como estado inteiro da tela (aviso e "tentando de novo" convivem com o conteúdo).
- **Nos apps:** as regras entram no teste de arquitetura de cada app. Homer: os cinco `stateIn(…, Eagerly)` com
  motivo escrito (`PostDetailsViewModel` e outros) viram uma lista de exceções ou passam a ler o estado local; decisão
  na migração.

## 41. O que do Now in Android fica de fora, e por quê (25/11)

- **Room offline-first como padrão:** o padrão tem os três jeitos de um assunto (decisão 25); o offline-first do NiA
  é o meio a meio, que entra quando o assunto pede, pelo `sync` do CoreKit-Android. O Homer é online.
- **Use cases obrigatórios:** o `domain/` é puro e não conhece repositório (decisão 17). Um use case só quando duas
  ViewModels repetem a mesma combinação de repositórios, em `data/<assunto>/` com `operator fun invoke`.
- **Sincronização própria com WorkManager:** já existe o `SyncWork` do CoreKit-Android com o Worker do app.
- **Flavors `demo`/`prod`:** dobrariam as variantes; os dados de exemplo das capturas vêm dos `XSamples`.
- **CI (item 12):** adiado até 29/11, quando entrou a decisão 50. O CI roda os testes com
  `-Proborazzi.test.verify=false` (o ATF vale, a comparação de pixel fica no "Pesado" e no Mac do dono) e nunca gera
  o perfil (que é do aparelho de verdade). O `assembleRelease` e o `:benchmarks:assemble` continuam na máquina, antes
  de cada envio.
- **Módulos `core:*` e por feature (itens 13 e 14):** só com um gatilho medido: o build incremental do `:app` passando
  de um limite combinado, uma feature que precisa existir fora do app, ou as regras de fronteira do teste de
  arquitetura difíceis de manter. Antes de qualquer módulo, tirar os ciclos entre features e o `core/` que importa
  `feature/`. Até lá, o `feature/<x>/navigation/` é o par `api`/`impl` num pacote só.
- **Outros do NiA (item 15):** dependency-guard é opcional e não entra agora (útil no Homer, que tem muitos SDKs);
  gráfico de módulos, Jacoco, badging e app de catálogo não entram (sem módulos; cobertura não é métrica do padrão; o
  `:sample` do DSKit-Android já é o catálogo).
- **Nos apps:** nada a fazer além de não adotar; quem quiser um destes abre uma decisão nova aqui.

## 42. Extensão que não se justifica no app também não vai para o DSKit (25/11)

- **O achado:** a regra das extensões (`ARQUITETURA.md`, "Onde mora cada tipo de regra") dizia que renomear uma
  chamada de uma linha não se justifica, citando `screenBackground()`, e na mesma frase mandava para o DSKit a
  "necessidade de todo app (fundo de tela, largura legível no iPad)". As duas partes se contradiziam: o Minha Micro
  Área tinha `screenBackground()` e `readableWidth()` e as listava como pendência a subir para o DSKit.
- **Mudou:** um critério só, onde quer que a extensão more. O DSKit recebe, com tag nova, a extensão que já se
  justifica (esconde uma decisão que pode mudar, junta vários passos repetidos ou dá nome ao que não é óbvio) e que
  todo app usaria; o que não se justifica num app não se justifica no DSKit. Fundo de tela e largura legível no iPad
  são uma linha cada e ficam escritos na tela.
- **Por quê:** levar para a lib não muda o custo de quem lê (abrir outro arquivo, agora em outro repositório) e ainda
  pede tag nova e o gêmeo no DSKit-Android.
- **Descartado:** subir `screenBackground` e `readableWidth` para o DSKit e o DSKit-Android; manter as duas só no
  app.
- **Nos apps:** extensão de uma linha volta a ser escrita na tela. Minha Micro Área: feito em 25/11 (54 usos, as duas
  extensões apagadas, a pendência tirada do `ARQUITETURA.md` dele). Os outros apps, na próxima vez que alguém mexer
  neles.

## 43. Android: a tela fixa a língua em pt-BR, sem copiar os textos das bibliotecas (25/11)

- **Problema:** o app é só pt-BR, mas o padrão (`values/`) do DSKit-Android e do Material 3 é inglês. Num aparelho em
  inglês, o Android lia "Close" e "Try again" no meio do app. O esqueleto e o Homer copiavam os textos do DSKit para o
  `res/values/dskit_strings.xml`, conferidos por um `DSKitStringsTest`, e o Material 3 e o Airship continuavam em
  inglês.
- **Decisão (dono, 25/11):** toda `Activity` chama `useAppLocale()` (`core/locale/AppLocale.kt`) no
  `attachBaseContext`. É um `applyOverrideConfiguration` com só a língua. Cada biblioteca passa a ler o próprio
  `values-pt-rBR`, e o `LocalConfiguration` do Compose fica em pt-BR. A cópia e o `DSKitStringsTest` saíram. O teste
  de arquitetura pega a `Activity` sem a chamada, e o `AppLocaleTest` lê o DSKit num aparelho em inglês.
- **App Bundle sem corte por língua** (`bundle.language.enableSplit = false`): com o corte, a Play não instalaria o
  pt-BR num aparelho em inglês. O lint (`AppBundleLocaleChanges`) acusa quando falta.
- **Testes em pt-BR:** o `robolectric.properties` tem `qualifiers=pt-rBR`, e as capturas estendem o
  `AppScreenshotTest`, que soma `+pt-rBR` ao `@Config` do DSKit. Uma captura que estende o `DSScreenshotTest` direto é
  pega pelo teste de arquitetura.
- **Descartado:**
  - manter a cópia: ela precisa de um teste a cada tag e não cobre o Material 3;
  - a API de língua por app (`LocaleManager`/`AppCompatDelegate`): só vale do Android 13 em diante sem AppCompat, e
    mostra uma escolha de língua nos Ajustes do sistema que o app não tem;
  - trocar o padrão do DSKit para pt-BR: o DSKit serve apps em outras línguas.
- **iOS:** nada a fazer, porque o sistema já escolhe a língua das bibliotecas pela do app.
- **Nos apps:** Homer Android, feito em 25/11. Um app Android só pt-BR que copia textos de biblioteca troca a cópia
  por isto.

## 44. O Claude Code acerta de primeira: regras por assunto, hooks e regras de arquitetura em segundos (26/11)

- **Problema:** no Homer o `CLAUDE.md` passou de 60 KB e o `ARQUITETURA.md` era só "consulta"; regra escrita era
  ignorada e o código era reescrito. O teste de arquitetura existia, mas morava no alvo de testes do app: rodá-lo pedia
  compilar o app (minutos), então só pegava o desvio no fim, quando alguém lembrava.
- **Mudou:**
  - **O texto que entra no contexto.** O `CLAUDE.md` fica com o que vale em toda tarefa. Cada assunto (telas,
    ViewModels, dados, domínio, composição, navegação, serviços, design system, textos, testes, projeto) ganha um
    arquivo em `.claude/rules/ios/` e `.claude/rules/android/`, com `paths:`, que o Claude Code carrega só quando lê ou
    edita um arquivo do escopo. A regra que uma ferramenta garante fica numa linha, com "(garantido: …)". O
    `ARQUITETURA.md` continua o desenho com o porquê. Uma pasta por plataforma (dono, 26/11), mesmo com as duas no mesmo
    repositório; app em dois repositórios (o Homer) tem a regra comum em arquivos gêmeos, que o hook compara (desde a 45, só avisa).
  - **As regras de arquitetura rodam sem o app.** iOS: `iOS/Tools/ArchitectureRules`, pacote de macOS sobre o
    `CoreKitArchitecture` (produto novo do CoreKit 0.1.26, só `Foundation`; a 0.1.27 compila cada regex uma vez) e o
    Harmonize 1.3.0 para as regras de estrutura. Android: o módulo JVM `:architecture`, com o Konsist 0.18.1. Os dois
    leem os fontes como arquivos: segundos, não minutos.
  - **Regras novas de estrutura** (dono, 26/11): toda tela com ViewModel, ViewModel `@MainActor @Observable final` sem
    navigator e com teste no espelho, fronteira entre features, domínio só de valores, rotas só em `Navigation/`,
    protocolo de repositório só com o dublê, ponte com o UIKit numa lista, dublê com estado protegido e em `#if DEBUG`,
    `swiftlint:disable` com motivo. No Android, as equivalentes (Konsist e `text-rules.tsv`) e o `catch` largo em
    `suspend`.
  - **SwiftLint no esqueleto**, com as regras genéricas do Homer (tokens do DSKit, API obsoleta, concorrência,
    `RetryPolicy.none`, `ISO8601DateFormatter`), `--strict` e baseline (`.swiftlint.baseline.json`): só o que é novo
    falha.
  - **Hooks do Claude Code** (`.claude/settings.json`): antes de gravar, as regras de texto baratas sobre o conteúdo
    proposto (bloqueia só o que é novo); depois, o lint no arquivo (e o `xcodegen` num arquivo novo); ao encerrar a
    tarefa, as regras de arquitetura da plataforma que mudou e o lint do que mudou, commitado incluído, liberando na
    terceira tentativa. Permissões barram o projeto gerado, os submódulos, os segredos e o `build/`, e perguntam antes
    do `project.yml`, dos entitlements, do lint e do `build-logic/`.
- **Por quê:** regra que o modelo precisa lembrar falha; regra que uma ferramenta confere no momento da edição não.
  E texto por assunto, carregado só onde vale, custa menos contexto que um `CLAUDE.md` inteiro em toda tarefa.
- **Descartado:** manter o teste no alvo do app e rodar `xcodebuild -only-testing` no hook (minutos por tarefa); uma
  pasta de regras para as duas plataformas juntas (o dono preferiu uma por plataforma); o Harmonize sozinho, refazendo
  as regras de texto que o `ArchitectureCheck` já tinha.
- **Nos apps:** o Homer iOS e o Android foram os pilotos (26/11, com baselines). Os outros (ReciboJá, Canetto,
  MagicPick, Minha Micro Área) na próxima vez que alguém mexer neles: CoreKit ≥ 0.1.27, o pacote ou o módulo de regras,
  o SwiftLint com baseline, `.claude/rules`, os hooks e o `CLAUDE.md` curto. A skill `novo-app-ios` já copia tudo.

## 45. Uma plataforma por sessão, com o prompt do gêmeo no fim (27/11)

- **Decisão (dono):** uma sessão do Claude Code trabalha só no repositório (aqui, na pasta `iOS/` ou `Android/`) em que
  foi aberta. A tarefa que vale para o outro lado termina com um bloco "Prompt para o gêmeo", pronto para colar numa
  sessão nova no outro repositório: o comportamento que mudou, os casos de teste aprovados, os textos e eventos exatos,
  o que é só de uma plataforma, os arquivos e o commit de referência, o texto novo dos arquivos gêmeos e o pronto de lá.
  O texto está no `CLAUDE.md` global.
- **Por quê:** o dono quer uma esteira por plataforma, do pedido ao pronto, sem a sessão do iOS escrever Kotlin (ou o
  contrário) no meio; os casos de teste aprovados atravessam o prompt, então a segunda plataforma não pergunta de novo.
- **Descartado:** as duas implementações na mesma sessão (a regra até 26/11); copiar só os textos gêmeos para o outro
  repositório na mesma sessão (uma exceção à regra por pouco ganho).
- **Nos apps:** os `CLAUDE.md` do Homer, do Recibo Já e do Canetto, dos dois lados, dizem isso. No Homer, o hook do fim
  da tarefa deixou de bloquear quando o `ARQUITETURA.md` ou uma "regra comum" fica diferente do gêmeo: avisa, e o texto
  vai no prompt. O "Pronto significa" pede o prompt entregue.

## 46. Dois repositórios: `reference-app-ios` e `reference-app-android` (27/11)

- **Decisão (dono):** o esqueleto se divide em dois repositórios privados, cada um com o projeto na raiz:
  `reference-app-ios` (o antigo `reference-app`, renomeado; o GitHub redireciona o endereço velho) e
  `reference-app-android` (novo, com o histórico da pasta `Android/` extraído por `git subtree split`). O
  `ARQUITETURA.md` e este arquivo são o mesmo texto nos dois; cada um tem o seu `CLAUDE.md`, `README.md`,
  `.claude/rules/` (plano, sem a pasta da plataforma) e hooks só da sua plataforma. O ponto de volta é a tag
  `pre-split-2026-11-27` no repositório do iOS.
- **Por quê:** a regra de uma plataforma por sessão (decisão 45) fica natural com um repositório por plataforma, como
  no Homer; e o app novo nasce do mesmo jeito.
- **Descartado:** manter o nome `reference-app` para o iOS (a simetria ajuda a achar o par); manter a pasta `iOS/`
  dentro do repositório do iOS (o Homer iOS tem o projeto na raiz); a fonte do `ARQUITETURA.md` só no iOS.
- **Nos apps:** a skill `novo-app-ios` cria dois repositórios locais, `<app>-ios` e `<app>-android`. O hook do fim da
  tarefa acha o gêmeo pelo nome da pasta (`-ios` ↔ `-android`) e avisa, sem bloquear, quando o `ARQUITETURA.md` ou o
  `DECISOES.md` fica diferente. Os apps existentes não mudam.

## 47. Mutação nos arquivos mudados e a skill `testes-primeiro` (27/11)

- **Decisão (dono):** antes do pronto, a mutação roda nos arquivos mudados do escopo (domínio, ViewModels, Data com
  regra), numa cópia do repositório: `Scripts/mutation.sh` (swift-mutation-testing v1.7.1, compilado de uma tag) e
  `scripts/mutation.sh` (PIT pelo convention plugin `<app>.mutation`). Meta: 80 % por arquivo e nenhum sobrevivente novo
  num arquivo em 100 %. Sobrevivente se resolve com teste, nunca mudando o código; equivalente só com o ok do dono, numa
  lista que o Claude Code pergunta antes de editar. A skill `testes-primeiro` é o fluxo: casos em linguagem natural
  aprovados pelo dono, testes escritos por um subagente Sonnet que não vê a implementação (o Opus na segunda falha
  seguida), implementação sem mexer neles, mutação. Manual, nunca num hook; também pelo botão do CI (decisão 50).
- **Por quê:** teste que passa sem pegar erro (asserção fraca, caso que falta) só aparece quando alguém muda a linha
  testada. No piloto (Events do Homer), a nota de cobertura parecia boa e a mutação achou o preço `"0"`, o limite de
  `isPast` e uma asserção que não via a primeira aparição.
- **Descartado:** o Muter (4 operadores, 13 mutantes contra 28, e um patch local para respeitar o `-only-testing`); o
  Arcmutate no Android (os filtros do PIT tiram o lixo do Kotlin de 41 % para 2 %); a mutação num hook (cerca de 1 h por
  feature no iOS).
- **Nos apps:** o Homer iOS e o Android foram os pilotos (27/11, Events). Os outros, quando migrarem para o padrão; a
  skill `novo-app-ios` já copia os scripts, as listas e a skill. Achado do caminho: no iOS, o executor do Xcode às vezes
  não fala com o simulador depois do build próprio de um mutante, e a ferramenta conta esse mutante como morto; o
  script trata como "sem veredito", repete o arquivo uma vez e sai com 2.
- **Ajustes de 28/11 (dono, um teste da esteira de ponta a ponta com uma feature descartada no Homer iOS):** os
  testes e o código se gravam só por `Write`/`Edit`, porque os hooks de gravação não veem um script (o subagente
  gravou por Python e escapou do lint); um caso negativo que passa contra o corpo neutro não volta ao subagente, e quem
  o prova é a mutação; numa branch feita a partir de outra branch de trabalho, a mutação leva `--base` ou a lista de
  arquivos. Só no iOS: o `Scripts/mutation.py` para quando há um simulador de pé sem aparelho (um do Xcode Previews,
  órfão desde 23/11, segurava 101 processos e quase toda a swap, e o `simctl` não o listava), mostrando o pid e o
  `kill -TERM`; e o comando da skill do Homer iOS usa o iPhone do `Scripts/test.sh` (o Xcode 27 não traz o 17 Pro).

## 48. As regras de tamanho do SwiftLint ficam desligadas (28/11)

- **Decisão (dono):** `closure_body_length`, `file_length`, `line_length`, `type_body_length`, `function_body_length` e
  `cyclomatic_complexity` saem do `.swiftlint.yml` (em `disabled_rules`, com o motivo ao lado), e as entradas delas
  saem da baseline.
- **Por quê:** a baseline do SwiftLint compara a violação pela mensagem inteira, e essas regras põem um número nela
  ("currently spans 74 lines"). Toda edição num arquivo antigo e grande muda o número e vira violação "nova", mesmo
  quando o arquivo encolhe. Na migração do ReciboJa isso obrigou a picotar telas SwiftUI só para o número bater, e um
  arquivo que trocava de pasta perdia todas as entradas antigas.
- **Nos apps:** o ReciboJa já desligou (28/11) e zerou as duas baselines. A skill `novo-app-ios` copia o lint deste
  repositório, então todo app novo já nasce sem elas. No Android, ver se as regras de tamanho do detekt/ktlint dão o
  mesmo problema com a baseline e perguntar ao dono.

## 49. Toda tela abre pela rota, e uma rota pode devolver um valor (29/11)

- **Mudou:** CoreKit 0.1.28 traz `Coordinator.navigate(to:type:onResult:)` e `finish(with:)`. O esqueleto ganhou um
  exemplo, o "Copiar de outro item" no editor: a rota `.itemPicker(excluding:)` abre em folha, lista os outros itens e
  devolve o escolhido; o editor copia título e anotação (`copy(from:)`), sem gravar. A linha de item foi para
  `DesignSystem/Components/ItemRow.swift`, porque agora duas telas a usam. Regra nova no teste de arquitetura:
  "screen opened outside the navigation" (`.sheet`/`.fullScreenCover` em `Features/` ou `App/`).
- **Por quê:** na paridade do ReciboJa com o esqueleto (29/11), 16 telas se relatavam à mão com `.trackScreen`, e 7
  abriam como folha local: paywall, onboarding, registrar pagamentos e quatro seletores que devolvem um valor por
  closure. A navegação só relata rota (item 9), então essas sumiriam do analytics. O dono escolheu que todas virem
  rota, e para os seletores um padrão de resultado, desenhado no CoreKit e aprovado por ele.
- **Limite:** a closure fica no `Coordinator` enquanto a tela está aberta; não sobrevive a o app ser morto (não há o
  que devolver a uma tela que não existe mais). Um valor de outro tipo não é entregue e a tela fica aberta.
- **Nos apps:** trocar toda `.sheet`/`.fullScreenCover` local por uma rota (a regra acha). ReciboJa: as 7 acima, em
  29/11. Os outros (Canetto, MagicPick, Homer, Minha Micro Área) quando passarem pela regra. No Android, o
  CoreKit-Android ganha o gêmeo por conceito numa sessão de lá, e o `ARQUITETURA.md` do reference-app-android recebe
  este mesmo texto.

## 50. CI no GitHub Actions, num runner self-hosted, sem envio para a loja (29/11)

- **Decisão (dono):** o iOS ganha CI no GitHub Actions, num runner self-hosted (um Mac à parte, já instalado). O
  `ci.yml` roda em todo PR e pelo botão: `swift test --package-path Tools/ArchitectureRules`, `swiftlint lint
  --strict --baseline` e os testes de unidade. Um push novo no mesmo PR cancela a rodada anterior. O `heavy.yml`
  ("Pesado") só roda pelo botão, escolhendo a branch: os testes de UI e depois `Scripts/mutation.sh --base
  origin/main`, um job depois do outro. Rodar acima de 30 min estimados é uma caixa do botão (o `--yes`), marcada
  só pelo dono. O simulador é um aparelho com nome, "ReferenceApp CI", criado no runtime mais novo do runner se
  faltar e desligado no fim (`Scripts/ci_simulator.py`); nunca um UUID fixo.
- **Branches (dono): GitHub flow com tags.** A `main` está sempre pronta para a loja e só recebe PR com o CI verde
  (sem branch protection: o GitHub só a oferece em repositório privado no plano pago; a regra é do processo); o trabalho vai em branches curtas, apagadas no merge. O
  fastlane só gera build de uma árvore limpa com o commit no GitHub e marca o commit: `v<versão>+<build>` no `upload`
  (nunca se move) e `v<versão>` no `release` (passa para o build novo quando a versão volta da rejeição; o `release`
  recusa um build sem a tag dele). Correção de uma versão da loja com a `main` à frente: branch a partir da tag.
- **Por quê:** os hooks do Claude Code só valem numa sessão dele; o CI confere o mesmo em todo PR, venha de onde vier.
  Num Mac à parte, o CI não disputa a máquina de trabalho (dois trabalhos pesados juntos travaram o Mac em 27/11). O
  GitHub flow porque um dono só, sem versões estabilizando em paralelo, não usa a `develop` (seria uma cópia atrasada
  da `main`) nem a `release/*` (a revisão da Apple já segura o build); a tag diz qual commit está em cada build.
- **Descartado:** CD (o `fastlane beta` por botão ou por tag), porque o envio para a loja continua à mão e com
  confirmação, e assim o CI não guarda segredo nenhum; runner hosted do GitHub (minutos de macOS pagos e o build frio a
  cada rodada); `push` na main (o PR já roda o mesmo); a mutação `--all` (algumas horas: à mão, com o ok do dono); os
  testes de UI em todo PR (lentos demais para cada push); o gitflow (`develop`, `release/*`, `hotfix/*`: dois merges
  por versão para um ganho que só aparece com versões em paralelo; migrável depois, criando a `develop` da `main`).
- **Corrige:** o "job de CI escrito e desligado" das decisões 47 e do `ARQUITETURA.md` nunca existiu num arquivo; o
  texto agora aponta para este CI.
- **Nos apps:** a skill `novo-app-ios` copia o `.github/` com o resto do commit (`git archive`), então o app novo
  nasce com o CI; ele usa o mesmo runner quando o runner atende o repositório novo (um runner da organização
  atende todos os repositórios do grupo dele). Num plano pago do GitHub, cada repositório liga a branch protection
  da `main` exigindo o job "Arquitetura, lint e testes de unidade". Os apps existentes ganham o CI e as tags do
  fastlane quando migrarem. O Android ganhou o gêmeo no mesmo dia (abaixo).
- **No Android (29/11):** o mesmo runner, os mesmos dois workflows e os mesmos nomes. O "CI" roda
  `:build-logic:convention:check`, `:architecture:test`, `ktlint`, `:app:lintDebug` e `:app:testDebugUnitTest
  -Proborazzi.test.verify=false` (item 12 da decisão 41), com o build dos testes (`:app:assembleDebugUnitTest`)
  num passo à parte, como no iOS. O "Pesado" roda o `verifyRoborazziDebug` (o runner é um Mac,
  como a máquina que grava; uma diferença só do runner vai para o dono, o CI nunca regrava) e depois o
  `scripts/mutation.sh --base origin/main`. A mutação ganhou o orçamento do iOS: estima pelo tamanho dos arquivos
  (o PIT não conta mutantes sem rodar), para acima de 30 min com a saída 3, e o `--yes` é a mesma caixa do botão. O
  "Ferramentas" (`scripts/ci_tools.sh`) confere o JDK 21 e o Android SDK e os passa aos passos seguintes, porque o
  serviço do runner não lê o perfil do shell e o checkout não tem `local.properties`. Nenhuma pasta nova fora do
  checkout: o `~/.gradle` já guarda o build cache e as dependências, e o Gradle trava o acesso concorrente. O Android
  ganhou também o fastlane (`build`, `upload`, `beta`, `release`, `status`) com as regras de tag do iOS: o bundle sai
  assinado com a chave de upload pelas propriedades `android.injected.signing.*` e com a versão pelas
  `referenceapp.versionCode`/`referenceapp.versionName` (o `android.injected.version.*` só vale no Android Studio), o `upload` vai ao teste interno e o
  `release` promove o build à produção. Aprovada, a versão espera o dono publicar, como o `release` do iOS (dono,
  29/11): a Play não segura um envio só, então a "Publicação gerenciada" do Play Console fica ligada em todo app, e o
  `release` lembra de conferi-la (a API não diz se está ligada). O esqueleto ainda não tem app na Play nem chave de upload: as lanes ficam
  prontas para o primeiro app que publicar, e a primeira versão vai à mão pelo Play Console.

## 51. O `.xcodeproj` fica fora do git, menos o `Package.resolved` (29/11)

- **Decisão (dono):** o projeto gerado pelo XcodeGen sai do git (`project.pbxproj`, o `contents.xcworkspacedata` e os
  dois schemes, que o `project.yml` já define). Fica só o `Package.resolved`
  (`App/ReferenceApp.xcodeproj/project.xcworkspace/xcshareddata/swiftpm/`), reincluído no `.gitignore`. Quem clona
  ou troca de branch roda `xcodegen generate` antes de abrir o Xcode; o CI, o fastlane e a mutação já rodam. No CI,
  o passo "Projeto e pacotes" resolve os pacotes com `-onlyUsePackageVersionsFromResolvedFile` (falha quando o
  `Package.resolved` não atende ao `project.yml`) e falha se a resolução o reescreve (a versão nova não foi commitada).
- **Por quê:** o projeto é gerado: commitá-lo só dá diff ilegível do `.pbxproj` a cada mudança no `project.yml` e o
  risco de um projeto commitado diferente do gerado. O `Package.resolved` é a exceção porque o `project.yml` pede
  `minorVersion`: sem ele, cada clone (o CI incluído) resolveria a última versão compatível do CoreKit, do DSKit e
  do Firebase, e a máquina do dono e o CI compilariam versões diferentes sem ninguém ver.
- **Descartado:** manter o projeto commitado com uma conferência de que é igual ao gerado (funciona, mas guarda um
  arquivo que ninguém lê); tirar o projeto inteiro, o `Package.resolved` junto (as versões deixariam de ser do commit);
  versões exatas (`exactVersion`) no `project.yml` (cada atualização do CoreKit viraria uma edição no `project.yml`, que
  pede o ok do dono).
- **Nos apps:** a skill `novo-app-ios` já não copia o `.xcodeproj`; o app novo herda o `.gitignore` e o passo do CI, e
  precisa commitar o `Package.resolved` gerado na primeira abertura. Nos apps existentes, na migração: `git rm
  --cached` do projeto, o `.gitignore` e o primeiro `Package.resolved` no git. Só do iOS: o Android não tem projeto
  gerado; as versões de lá têm faixa e lock próprios (decisão 53).

## 52. Documentação em camadas para o Claude Code, e caminho citado que não existe falha (29/11)

- **Decisão (dono):** cada camada carrega só o que precisa. O `CLAUDE.md` do projeto fica com o que vale em toda
  tarefa (verificação, as armadilhas que atravessam o app, flags, comandos): de 133 para 70 linhas. As armadilhas de um
  assunto vão para o `.claude/rules/` dele, que só carrega quando o Claude Code toca num arquivo do escopo (banco,
  `@Model` e cancelamento em `dados.md`, abertura e segundo plano em `composicao.md`, prova de regra e Harmonize em
  `testes.md`, XcodeGen e CI em `projeto.md`, que passa a cobrir `.github/` e `Scripts/`). Um procedimento de uma vez
  por máquina vira passo de skill (a instalação da mutação, na `testes-primeiro`). O `ARQUITETURA.md` ganha no topo
  "O padrão em uma página" e um sumário; este arquivo, o índice. Regra nova no teste de arquitetura
  (`DocumentedPathsTests`): todo caminho citado entre crases no `CLAUDE.md`, no `ARQUITETURA.md`, no `README.md`, nas
  rules e nas skills existe; só os caminhos das pastas do iOS (este arquivo e o `ARQUITETURA.md` também citam as do
  Android), com o que fica fora do git de propósito numa lista curta.
- **Por quê:** o `CLAUDE.md` entra em toda sessão; uma armadilha do banco ali ocupa contexto numa tarefa de texto. Os
  dois documentos do padrão somam 1.875 linhas e não tinham por onde começar. E a documentação derivava sem ninguém ver:
  `ios/textos.md` e `ios/design-system.md` (pastas de antes da divisão em dois repositórios), o caminho das flags no
  `CLAUDE.md` e o "job de CI escrito e desligado" (decisão 50). O Claude Code lê o documento como verdade.
- **Descartado:** dividir o `ARQUITETURA.md` em arquivos por seção (o hook compara o arquivo com o do Android, e a skill
  `novo-app-ios` o copia inteiro); uma decisão por arquivo no `DECISOES.md` (o índice resolve o "por onde começar"
  sem mudar o histórico); `@import` do `ARQUITETURA.md` no `CLAUDE.md` (carregaria 900 linhas em toda sessão).
- **Nos apps:** o `CLAUDE.md` de cada app passa a ter só o que vale em toda tarefa, e as armadilhas vão para as rules
  do assunto; a skill `novo-app-ios` copia este repositório, então o app novo já nasce assim. No Android, o
  equivalente numa sessão de lá: o `CLAUDE.md` enxuto, as armadilhas nas rules e a mesma conferência de caminhos no
  teste de arquitetura dele.
- **No Android (29/11):** o `CLAUDE.md` foi de 118 para 69 linhas. As capturas no Mac e a prova de regra foram para
  `testes.md`; o baseline profile e as variantes `.benchmark`, o CI, o fastlane e as versões (decisão 53), para
  `projeto.md`, que passou a cobrir `.github/`, `scripts/`, `fastlane/` e os `gradle.lockfile`; a mutação numa máquina
  nova, para a skill `testes-primeiro`. A regra é o `DocumentedPathsTest` do `:architecture` (`everyCitedPathExists`,
  `theRuleCatchesAStalePath`), com as pastas do Android, comparando nome a nome (o disco do Mac não diferencia
  maiúsculas), ignorando também a reticência de três pontos, e com os documentos e a árvore do repositório como
  entradas do teste (senão o Gradle o daria por atualizado depois de um arquivo apagado). Achou `android/testes.md` e
  `android/design-system.md` no `telas.md`, corrigidos.

## 53. Android: faixa da minor no catálogo e o lock do Gradle, como o `minorVersion` e o `Package.resolved` (29/11)

- **Decisão (dono):** as bibliotecas do Android pedem a versão mais nova da minor, como o iOS pede o CoreKit e o DSKit
  com `minorVersion`. O `gradle/libs.versions.toml` diz a faixa (`"[1.13.0,1.14)"`: de 1.13.0 até antes da 1.14), e
  o lock do Gradle (`<módulo>/gradle.lockfile` e o `settings-gradle.lockfile`, no git) diz o que compila. O build só
  usa o lock e falha quando ele não atende ao catálogo ou não tem uma dependência nova. A versão só sobe por
  `python3 scripts/libs.py update`, que leva os submódulos à tag mais nova da faixa e regrava os locks
  (`./gradlew resolveAndLockAll --write-locks`); o diff vai num PR, com a esteira.
- **Exatos, sem faixa:** AGP, Kotlin e KSP (o `includeBuild` faz um build só com os submódulos, e o AGP não aceita duas
  versões), os plugins e o que anda com um plugin (Hilt, Room, Roborazzi, benchmark, PIT), o BOM do Compose (a versão é
  uma data) e as versões do Android (SDKs, Java).
- **Submódulos:** o DSKit-Android e o CoreKit-Android entram pelo código, e a coordenada do catálogo é trocada pelo
  `includeBuild`: a faixa (`dskit = "[0.1.18,0.2)"`) diz a minor, e o lock é o commit do submódulo, que tem de ser uma
  tag dentro dela.
- **Duas proteções que a faixa pedia** (`DependencyLocking.kt`, no `build-logic`): um módulo pedido por faixa nunca
  pega alfa, beta ou rc (o Maven põe `1.13.1-rc01` antes de `1.14`); e cada classpath de compilação segue o de
  execução. Sem a segunda, no primeiro lock (29/11), o lifecycle compilaria na 2.11.1 e rodaria na 2.11.0: a 2.11.1
  saiu sem todos os artefatos do grupo atômico do androidx, e só a execução os tem.
- **No CI:** o passo "Versões" (`python3 scripts/libs.py check`) confere os submódulos e roda o
  `./gradlew checkDependencyLocks`, que compara cada faixa declarada numa configuração com a versão travada nela.
  Existe porque, para um lock fora da faixa, o Gradle 9.6 só diz "has no target nodes". Provado com o piso do
  `activityCompose` acima do lock e com o do `corekit` acima da tag, plantados e desfeitos. Uma dependência nova fora
  do lock o próprio Gradle recusa, com recado claro ("not part of the dependency lock state").
- **Por quê:** o mesmo do iOS (decisão 51): cada máquina e o CI compilam as mesmas versões, que mudam num commit, e
  a atualização não edita o catálogo, que pede o ok do dono.
- **Descartado:** versões exatas com o Dependabot abrindo um PR por versão nova (mais comum no Android, mas a versão
  nova chega como edição no catálogo); a dependency verification do Gradle (protege o artefato, não escolhe a versão).
- **Nos apps:** os apps Android ganham as faixas, o `DependencyLocking.kt`, os locks, o `scripts/libs.py` e o passo do
  CI quando migrarem. No iOS nada muda: é o que o `minorVersion` e o `Package.resolved` já fazem.

## 54. A baseline do SwiftLint zerada (29/11)

- **Decisão (dono):** o esqueleto não carrega dívida de lint: a `.swiftlint.baseline.json` é `[]`, com as 79 entradas
  corrigidas no código. A ordem dos imports, o `_` nos números e as vírgulas finais saíram pelo `swiftlint --fix`
  (conferido: nada além dessas três regras mudou); o resto à mão (atributos na linha que a configuração pede, o `!`
  dos testes, o `v1`, o comentário de documentação solto, as cadeias de chamadas). Duas mudanças de regra, com o ok do
  dono: `function_parameter_count` aceita até 7, porque o `NetworkServing` do CoreKit tem pedidos com 6 e 7
  parâmetros e todo dublê dele repete a assinatura; e a mensagem do `ds_progress_view` aponta o `DSLoadingState` do
  DSKit (citava componentes que não existem). Feriados e a tela de abertura usam o `DSLoadingState`; na abertura,
  sobre a cor de destaque, com `.tint` e `.foregroundStyle` em `Color.onAccent`.
- **Por quê:** o esqueleto é copiado por todo app novo: uma baseline com 79 entradas ensinava que dívida é normal e
  passava para cada cópia. E nenhuma regra é desligada para zerar a conta: nada de `swiftlint:disable` novo; quando o
  código não pode mudar, a regra muda com o ok do dono, para todos os arquivos.
- **Descartado:** `swiftlint:disable:next` nas seis assinaturas do `NetworkServing` (contorna a regra arquivo a
  arquivo); deixar as seis na baseline; mudar a API do CoreKit agora (um tipo de pedido no lugar dos parâmetros: fica
  para uma sessão do CoreKit, se o dono quiser).
- **Nos apps:** a skill `novo-app-ios` copia o lint e a baseline vazia, então o app novo nasce sem dívida. Nos
  existentes, zerar a baseline na migração, do mesmo jeito. No Android, o equivalente numa sessão de lá: zerar as
  baselines do ktlint e do Android Lint, sem desligar regra.
- **No Android (29/11):** não havia baseline do ktlint nem do Android Lint, nem supressão no código (`@Suppress`,
  `ktlint-disable`, `@SuppressLint`, `tools:ignore`). Duas regras do ktlint estavam desligadas desde o esqueleto
  (`property-naming` e `filename`): ligadas, o código passa sem correção, e o dono as ligou para não deixar entrar
  dívida nova. A tarefa `ktlint` não passava pelo `build-logic` nem pelos `*.gradle.kts` (só o hook, arquivo a arquivo), e
  lá havia um import fora de ordem no `RoborazziConventionPlugin.kt`, corrigido. Agora o `.ktlint` confere, em cada
  módulo, o `src/` e os `.kts` dele, e a raiz o aplica para conferir o `build-logic/` e os `.kts` dela, com o
  `java-base` (sem ele o ktlint-cli tem duas variantes iguais para o Gradle) e o lock de versões da 53. No Android Lint continuam desligadas só as três de "há versão
  mais nova" (`AndroidGradlePluginVersion`, `GradleDependency`, `NewerVersionAvailable`), que dependem do dia e não do
  código. O carregamento já era o `DSLoadingState` do DSKit-Android, com legenda (`message`) ou sem, e a tela de abertura
  troca o indicador pelo `LocalDSLoadingIndicator` (o `Color.onAccent` de lá). A regra de lint do DSKit-Android
  (`DSProgressIndicator`) só pegava o `CircularProgressIndicator()` sem argumentos; o dono decidiu corrigi-la na lib,
  para valer em todos os apps. Desde o DSKit-Android 0.1.19, todo indicador indeterminado do Material fora do DSKit é
  erro, com ou sem argumentos; ficam livres o determinado (`progress = …`) e o escrito direto no
  `LocalDSLoadingIndicator provides { … }` (um lambda guardado num `val` antes do `provides` é erro).

## 55. Todo texto de tela está no String Catalog (29/11)

- **Decisão (dono):** regra nova no teste de arquitetura (`CatalogTextsTests`): todo texto que uma tela desenha está no
  `Localizable.xcstrings`. Ela lê o primeiro literal de `Text`, `Button`, `Label`, `TextField`, `SecureField`, `Toggle`,
  `navigationTitle` e `ProgressView`, e os literais de `title:` e `message:` (os componentes do DSKit), e deixa de fora
  o `#if DEBUG` (previews e dados de exemplo), os comentários e o texto com interpolação (a chave dele é `%@`/`%lld`).
  Junto, a regra do catálogo (decisão 33) pega também a propriedade ou a função `String` que devolve um ternário de
  dois literais (o `screenTitle` do editor de Itens, que virou `LocalizedStringResource`), e o `ds_progress_view` pega
  o `ProgressView` com legenda.
- **Por quê:** o `xcodebuild` não grava o catálogo, só um build dentro do Xcode, e o Claude Code nunca compila lá. Em
  29/11 faltavam quatro textos: "Editar item" (o ternário `String`, que o Xcode extrai só no primeiro ramo) e os três
  do seletor de itens da decisão 49. Num app de uma língua só o texto aparece igual, e o erro só surge no dia de uma
  tradução, ou no catálogo que o dono revisa.
- **Descartado:** compilar no Xcode pelo MCP a cada texto novo (depende do Xcode aberto e não vale no CI); um script
  que regera o catálogo (o formato é do Xcode, e um script que escreve nele briga com o próximo build).
- **Nos apps:** o teste vem com a skill `novo-app-ios`. Nos apps existentes, na migração: rodar a regra, acrescentar o
  que faltar no catálogo e manter. No Android, o equivalente numa sessão de lá, se fizer sentido: lá os textos moram
  no `strings.xml` e a tela os lê por `stringResource`; ver numa sessão de lá se o lint ou o teste de arquitetura já
  barra um literal no Compose.
- **No Android (29/11):** a regra já existia no teste de arquitetura ("literal text in a screen", desde o esqueleto):
  `Text("…")` e os argumentos `title`, `message`, `label`, `text`, `headline`, `supporting` e `contentDescription` com
  literal, em `feature/`, `designsystem/` e `app/`. Lá não há o problema do `xcodebuild`: o `strings.xml` é o próprio
  arquivo, e um `stringResource` com chave que não existe não compila. A brecha era o texto que um componente do
  DSKit-Android recebe por posição (`DSButton("Salvar", …)`, `DSListItem("…")`), e a regra passou a pegá-lo, menos o
  `DSPreview…` dos previews; o dado de exemplo (`XSamples`) não passa por um componente. Como as outras desse teste, ela
  lê linha a linha: um literal na linha seguinte ao `DSButton(` escapa.

## 56. O CI não deixa processo vivo no runner (30/11)

- **Decisão (dono):** todo job do CI termina sem deixar processo dele no runner, passe, falhe ou seja cancelado. No
  Android, os dois workflows desligam o daemon do Gradle (`GRADLE_OPTS: "-Dorg.gradle.daemon=false"` no nível do
  workflow) e cada job termina com o passo "Encerrar daemons" (`if: always()`, `scripts/ci_stop_daemons.sh`): encerra
  os processos `java` cujo ambiente tem o `RUNNER_TRACKING_ID` do job (o daemon do Gradle, os workers e o daemon do
  Kotlin, que nasce à parte do Gradle e sobrevive ao build, filho do launchd, até 2 h ocioso) e termina o log com
  "Nada do job ficou vivo" ou um aviso com o que ficou. O macOS mostra ao dono o ambiente de um `java` (`ps -E`); só
  esconde o dos binários do sistema. Nunca `pkill -f KotlinCompileDaemon` nem `./gradlew --stop` (a primeira versão,
  de 30/11): os dois alcançam os daemons de outro job, porque o `~/.gradle` e a pasta do daemon do Kotlin são do
  usuário do runner. O `gradle.properties` não muda: o daemon continua ligado no Mac do dono. No iOS, cada job termina com o passo "Encerrar simuladores e processos" (`if:
  always()`, `python3 Scripts/ci_simulator.py down`): encerra os processos do job que ainda rodam (pelo
  `RUNNER_TRACKING_ID` que o runner põe no ambiente, ou pela pasta de trabalho no checkout ou na worktree da mutação,
  porque o macOS esconde o ambiente do `xcodebuild`), desliga os simuladores do job ("ReferenceApp CI", "ReferenceApp
  Mutation", os clones `XMR-<pid>-…` cuja ferramenta já parou e os "Clone N of …", apagados; o clone de uma mutação
  viva é de outro job e fica) e termina o log com "Nada do job ficou vivo" ou um aviso com o que ficou. Só por nome, pelo id e pela pasta do job, nunca `simctl shutdown all` nem `pkill` por nome: o Mac é
  dividido. Medido em 30/11: `swift test` e o SwiftLint não deixam nada; o `xcodebuild` desliga o simulador sozinho
  no fim e num SIGINT, mas morto com SIGKILL deixa o "ReferenceApp CI" ligado com 218 processos, filhos do launchd e
  sem o ambiente do job, que a limpeza do próprio runner não acha.
- **Por quê:** o runner é um Mac só (o MacBook Air), dividido entre os jobs do iOS e os do Android. O Gradle deixava
  daemons vivos até 3 h, cada um com até 4 GB de heap (`org.gradle.jvmargs=-Xmx4096m`), e a mutação do iOS parou duas
  vezes por falta de memória de troca.
- **Descartado:** `org.gradle.daemon=false` no `gradle.properties` (tiraria o daemon também do Mac do dono, onde ele
  economiza a partida de cada build); só o `--stop` no fim, sem desligar o daemon (um job cancelado no meio de um passo
  ainda deixaria o daemon até o passo final, e um runner que cai antes dele, para sempre); diminuir o heap (o
  `includeBuild` do DSKit e do CoreKit fica sem memória com menos); o Kotlin `in-process` no CI (some o daemon do
  Kotlin, mas cada chamada do Gradle compila numa JVM fria).
- **Nos apps:** a skill `novo-app-ios` copia o `.github/` com o resto do commit. Nos apps existentes, junto com o CI,
  na migração: no Android, o mesmo `env` e o mesmo passo final em cada job que chama o Gradle; no iOS, o
  `Scripts/ci_simulator.py` com os nomes dos simuladores e a pasta da mutação do app, e o mesmo passo final em todo
  job. Urgente onde há mutação no CI: no primeiro PR com o passo (30/11), ele desligou dois clones `XMR-` ligados de
  um "Pesado" do ReciboJa cancelado um minuto antes no mesmo runner (o runner matou a ferramenta e deixou os clones).

## Pendências fora do ReferenceApp

- Os `ARQUITETURA.md`/`CLAUDE.md` de cada app: reescrever a partir deste repositório. Feito: o `CLAUDE.md` global
  (enxugado em 20/11/2026) e a skill `novo-app-ios` (copia o último commit).
- Cada app existente (iOS e Android juntos): os itens acima, com o ok do dono e suítes verdes a cada feature. Minha Micro Área: migrado em 22/11/2026 (o que ficou pendente está no `ARQUITETURA.md` dele).
- DSKit/DSKit-Android: `appName` morto no tema.
- ~~String Catalog vazio~~: preenchido por um build no Xcode em 17/11 (39 textos). Texto novo pede um build no Xcode
  antes do commit (armadilha no `CLAUDE.md`).
