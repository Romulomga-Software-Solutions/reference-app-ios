# Arquitetura do Reference App (iOS e Android)

Como o app é organizado, onde mora cada tipo de regra e onde pôr uma coisa nova. **O ReferenceApp é o esqueleto de
todos os apps e a fonte do padrão:** o `CLAUDE.md` global aponta para cá, a skill `novo-app-ios` copia o último commit
deste repositório (não tem cópia própria) e cada app segue o que está aqui; o que um app tem a
mais (rede, login, widget) entra no `ARQUITETURA.md` dele, as nuances (flags, decisões da entrevista) no `CLAUDE.md` e
as armadilhas de cada assunto no `.claude/rules/` dele.
Quem muda a organização, ou uma regra, muda na mesma entrega o código, este documento, o `DECISOES.md` e o teste de
arquitetura, com as suítes verdes. As decisões tomadas na revisão de 2026-11-17, com
o porquê, o que foi descartado e o que conferir em cada app, estão em [`DECISOES.md`](DECISOES.md).

> **Dois repositórios** desde 27/11/2026 (decisão 46): `reference-app-ios` e `reference-app-android`, cada um com o
> projeto na raiz. Este arquivo e o `DECISOES.md` são o mesmo texto nos dois (o hook do fim da tarefa avisa quando um
> fica diferente do outro). As partes "Android" descrevem o que existe lá, ao lado do iOS; o que muda por plataforma
> está dito onde aparece. Cada app tem uma cópia deste arquivo com o que ele tem a mais.

O `CLAUDE.md` do projeto guarda só o que vale em toda tarefa (verificação, flags, comandos e as armadilhas que
atravessam o app); aqui fica a forma, com o porquê. As regras que o Claude Code precisa ao mexer num arquivo moram em
`.claude/rules/` de cada repositório, um assunto por arquivo, cada um limitado às pastas dele, com as armadilhas do
assunto e dizendo de que seção daqui veio; as que uma ferramenta garante (lint, teste de arquitetura, hook) aparecem lá
numa linha, com "(garantido: …)". Decisões 44 e 52.

## O padrão em uma página

Quem chega lê isto; o resto do arquivo é o detalhe de cada linha, com o porquê.

1. **Camadas:** a View só desenha → a ViewModel tem o estado e as regras da tela → o store ou o repositório é a fonte
   da verdade e entrega um fluxo → serviço e rede → o domínio, só modelos e regras puras (`Foundation`). A dependência
   só desce. ([Camadas](#camadas))
2. **Toda tela tem ViewModel**, montada só na navegação; o `init` não lê nada. Sem singleton nem service locator;
   protocolo só onde há troca real. ([Telas e ViewModels](#telas-e-viewmodels), [DI](#di))
3. **A tela segue um fluxo** do store: nunca guarda a lista "dela" nem segura modelo do banco ou DTO.
   ([Dados](#dados-o-store-é-a-fonte-da-verdade))
4. **Cada assunto escolhe um dos três jeitos:** offline, online ou meio a meio com sync; na dúvida, offline.
   ([Os três jeitos de um assunto](#os-três-jeitos-de-um-assunto))
5. **Toque duplo:** toda ação assíncrona que grava, envia, apaga, abre ou pergunta passa por `SingleFlight`; o botão lê
   `isRunning`. ([Toque duplo](#toque-duplo-singleflight))
6. **Salvar que falha** mantém a tela com o digitado e avisa; nunca fecha calado. Cancelamento não é falha.
   ([Uma ação de ponta a ponta](#uma-ação-de-ponta-a-ponta-salvar-item))
7. **Toda tela abre pela rota**, e uma rota pode devolver um valor; a ViewModel nunca segura a navegação.
   ([Navegação](#navegação))
8. **O tempo entra por parâmetro:** nada lê `Date()` numa View, numa ViewModel ou no domínio.
   ([Onde mora cada tipo de regra](#onde-mora-cada-tipo-de-regra))
9. **Textos** no String Catalog (pt-BR); texto que depende de decisão sai da ViewModel e é testado ali. **Telemetria**
   nunca identifica alguém, e uma chave nos Ajustes desliga tudo. ([Textos](#textos-e-localização),
   [Analytics](#analytics-firebase-e-o-que-mais-o-app-usar))
10. **Base comum:** o não visual no CoreKit, o visual no DSKit (e os gêmeos Android); nunca recriar no app o que eles
    têm. ([Projeto](#projeto))
11. **Regra verificável é garantida por ferramenta:** lint, teste de arquitetura em segundos (cada regra provada por
    uma violação plantada), hooks do Claude Code e CI em todo PR; violação antiga vai para uma baseline que só diminui.
    ([Teste de arquitetura](#teste-de-arquitetura), [Testes](#testes-cada-regra-testada-uma-vez-onde-ela-mora))
12. **Processo:** GitHub flow (branch curta, PR com CI verde, squash); cada build enviado é uma tag; uma sessão do
    Claude Code mexe numa plataforma só e entrega o prompt para o gêmeo. ([Projeto](#projeto))

Coisa nova e não sabe onde pôr: [Onde pôr uma coisa nova](#onde-pôr-uma-coisa-nova). Por que algo é assim: o índice
do [`DECISOES.md`](DECISOES.md).

## Sumário

- [Camadas](#camadas) · [Composição](#composição-app) · [Domínio](#domínio-o-negócio-sem-infraestrutura) ·
  [Dados](#dados-o-store-é-a-fonte-da-verdade) · [Os três jeitos de um assunto](#os-três-jeitos-de-um-assunto) ·
  [Sessão](#sessão-app-com-conta)
- [Telas e ViewModels](#telas-e-viewmodels) · [Textos e localização](#textos-e-localização) ·
  [Ícones](#ícones-designsystemsymbolswift) · [DI](#di) · [Navegação](#navegação) ·
  [Analytics](#analytics-firebase-e-o-que-mais-o-app-usar)
- [Projeto](#projeto) · [Mapa das pastas (iOS)](#mapa-das-pastas-ios) ·
  [Mapa das pastas (Android)](#mapa-das-pastas-android)
- [Uma ação de ponta a ponta](#uma-ação-de-ponta-a-ponta-salvar-item) · [Toque duplo](#toque-duplo-singleflight) ·
  [Onde pôr uma coisa nova](#onde-pôr-uma-coisa-nova)
- [Testes](#testes-cada-regra-testada-uma-vez-onde-ela-mora) · [Teste de arquitetura](#teste-de-arquitetura)

## Camadas

```
View  ──>  ViewModel  ──>  ReferenceAppStore (Data/: SwiftData, a fonte da verdade; entrega modelos de negócio)
  │          │   ▲                  │
  │          │   └── values(read) ──┘   o fluxo: o valor atual, e de novo a cada gravação
  │          ├──>  serviço de sistema ou de terceiros (Services/)  ──>  SDK (Firebase)
  │          └──>  Domain/ (modelos de negócio e regras: só calcula)
  └── recebe a ViewModel pronta do Destination.resolve (Navigation/)

Todos usam o Domain/; o Domain/ não conhece ninguém. O @Model (ItemRecord) não sai de Data/.
```

| Camada | iOS | Android | O que mora ali |
|---|---|---|---|
| Tela | `Features/<Feature>/<Tela>View.swift` (feature de uma tela) ou `Features/<Feature>/<Tela>/<Tela>View.swift` (duas ou mais) | `feature/<x>/<Tela>Screen.kt` (feature de uma tela) ou `feature/<x>/<tela>/<Tela>Screen.kt` (duas ou mais): a `XRoute` recebe a ViewModel, a `XScreen` só estado e callbacks | Layout, foco, teclado, diálogos, Dynamic Type, acessibilidade, textos fixos. Nenhuma regra. |
| ViewModel | `<Tela>ViewModel.swift` (`@MainActor @Observable final class`) | `<Tela>ViewModel.kt` (`@HiltViewModel`, `StateFlow` pelo `stateInScreen`) | Estado da tela (lido do store), regras de tela, textos que dependem de decisão, avisos, trava de toque duplo. |
| Dados | `Data/Store/` (o banco: `ReferenceAppStore`, `Schema`, `StoreFactory`) + `Data/<Assunto>/Store+<Assunto>.swift` (buscas, escritas e conversão) | `data/store/` (o banco: `AppDatabase`, `StoreLauncher`) + `data/<assunto>/` (`@Entity`, DAO, repositório) | A fonte da verdade: guardar e buscar; o `@Model` (`ItemRecord`) mora aqui e só aqui, e o store entrega modelos de negócio (`Item`). Não conhece tela. |
| Domínio | `Domain/<Assunto>/` (pasta do app, nunca pacote) | pacote `domain/` no módulo `app` | Os modelos de negócio (`struct Item`) e as regras que só calculam (`ItemTitle`). Só `Foundation`/`CryptoKit`; o tempo entra por parâmetro. |
| Serviços | `Services/<Assunto>/` | `core/<assunto>/` | Sistema e terceiros: preferências (`Settings/AppSettings`, sobre o `UserDefaults`), notificações, arquivos, SDKs que o CoreKit não cobre. Analytics é do CoreKit; o app tem só `Services/Analytics/AppEvent.swift`. |
| Visual comum | `DesignSystem/` | `designsystem/` | O que é visual e não é tela: ícones (`Symbol`), avisos comuns, layout, modificadores, `Components/`. |
| Composição | `App/` (`ReferenceAppApp`, `RootView`, `DependencyContainer/`) | `app/` (`ReferenceApplication`, `MainActivity`, `AppRoot`) + `di/` (módulos do Hilt, `LaunchOptions`) | O único lugar que monta implementações e lê flags de launch. Nenhuma tela além da `RootView`. |
| Navegação | `Navigation/` (`Destination.swift`, `MainTabView.swift`) | `feature/<x>/navigation/` (as chaves e as entradas de cada feature) + `app/` (`MainTabs`, `TopLevelDestination`) | As rotas tipadas, a montagem de cada tela (o único lugar que monta ViewModel) e a casca da navegação (abas; num app com login, a da entrada também). |

A dependência só desce: a tela conhece a ViewModel; a ViewModel conhece o store, os serviços e o `Domain/`; o
`Domain/` não conhece ninguém; `Data/` conhece o `Domain/` e não conhece tela (não importa SwiftUI, DSKit nem UIKit).

### Onde mora cada tipo de regra

- **Do negócio** (o que é um item, quando um título vale, um cálculo de valor), ou só calcula (entra valor, sai valor,
  sem banco, SDK, `UserDefaults` nem relógio), ou se repete em duas telas: `Domain/<Assunto>/`, com teste em
  `Tests/Domain/<Assunto>/`. Android: `domain/` com JUnit.
- **De uma tela** (o que mostrar, quando habilitar o botão, qual texto mostrar, o aviso de que a gravação falhou): a
  ViewModel.
- **Do banco** (gravar, desfazer o que ficou pela metade, registrar a falha, o fluxo): o store, em `Data/`, e as
  escritas e a conversão de cada assunto em `Data/<Assunto>/`. O store devolve se deu certo; quem avisa é a tela.
- **Texto montado a partir de objeto do banco**: `Data/`, nunca `DesignSystem/`.
- **Visual que não é tela** (ícones, avisos comuns, layout, modificadores, componentes): `DesignSystem/`.
- **Extensão de um tipo do sistema**: junto de quem usa; usada em dois lugares ou mais, na pasta que combina com o que
  ela é (visual em `DesignSystem/`, cálculo em `Domain/`, sistema em `Services/`).
- **Tempo.** Nada lê `Date()` nem `Date.now` numa View, numa ViewModel ou no `Domain/` (o teste de arquitetura barra).
  A ViewModel que depende da hora recebe `now: () -> Date` pelo `init`, e o `Destination.resolve` passa `Date.init`;
  no teste, uma data fixa. Regra do domínio recebe a data por parâmetro. Não há classe de relógio nem raiz no
  container. **Exceção:** app com tela que precisa virar o dia sozinha enquanto está aberta (uma tela "Hoje") usa um
  relógio observável que avisa à meia-noite e na volta ao app; hoje só o Minha Micro Área (`AppClock`). Se um segundo
  app precisar, ele sobe para o CoreKit.
- **Extensões e modificadores precisam se justificar.** Só nasce extensão que faz ao menos uma destas coisas: esconde
  uma decisão que pode mudar e tem de mudar num lugar só (`Symbol`, `DSToastMessage.saveFailed`); junta vários passos
  que se repetem juntos em duas telas ou mais; dá nome a algo que não é óbvio ao ler. Renomear uma chamada de uma linha
  não se justifica (`screenBackground()` para `.background(Color.background.ignoresSafeArea())` só obriga quem lê a
  abrir outro arquivo), e nada se cria "para quando precisar". O DSKit não muda esse critério: vai
  para lá, com tag nova, a extensão que já se justifica e que todo app usaria; o que não se justifica num app não se
  justifica no DSKit (fundo de tela e largura legível no iPad são uma linha cada e ficam escritos na tela).
- Nada de `Utils/`, `Helpers/`, `Extensions/`, `Views/`, `ViewModels/` nem `Core/` (o teste de arquitetura barra), e
  nada de `Components/` na raiz de `Sources/`: cada coisa mora pelo que ela é, e uma pasta "de utilidades" vira gaveta.

## Composição: `App/`

`App/` tem só a raiz do app; toda tela, inclusive a que a raiz mostra sem rota, mora em `Features/`.

```
App/
├── ReferenceAppApp.swift       @main: pede o lançamento e aplica o tema
├── RootView.swift          .ready → as abas; .degraded → a tela de recuperação do banco
└── DependencyContainer/
    ├── DependencyContainer.swift          o núcleo: as raízes e o init que as liga, sem ligar nada
    ├── DependencyContainer+Live.swift     o app de verdade
    ├── DependencyContainer+Server.swift   o lado do servidor: startSync, Connectivity
    ├── DependencyContainer+Preview.swift  o app de mentira, idêntico no formato (#if DEBUG)
    └── DependencyContainer+Launch.swift   LaunchOptions, AppLauncher e AppLaunch
```

O que cada arquivo faz, na ordem em que roda ao abrir o app (decisão 31):

```
ReferenceAppApp.init (@main, síncrono, na thread principal)
   └─ AppLauncher.start()                                   ← +Launch
         ├─ hospedando testes / --uitests → .ready(.preview())    ← +Preview
         └─ senão
               ├─ startAnalytics            antes do banco: um crash na migração chega ao Crashlytics   ← +Live
               ├─ registerBackgroundSync    antes de o app terminar de abrir; a rodada espera o container ← +Server
               └─ open                      o banco fora da thread principal, uma vez por processo
                     ├─ abriu    → live(modelContainer:) → .ready(container)    ← +Live
                     └─ não abriu → .degraded
RootView
   ├─ .opening   → Destination.storeOpening() (a cor da tela de lançamento; "Preparando seus dados…" depois de 1 s);
   │               guarda o deep link que chegar
   ├─ .ready     → MainTabView (o app), que abre o link guardado
   └─ .degraded  → Destination.storeRecovery() (a tela de recuperação)
```

- **`+Launch`**: `LaunchOptions` lê **uma vez** os argumentos do processo (`--uitests`, `--seed`,
  `--force-degraded-store`, `--slow-store-open`) e se o app hospeda os testes de unidade; em Release é sempre "nenhuma
  opção". É o único arquivo que lê `ProcessInfo` (o teste de arquitetura barra o resto). O `AppLauncher` (observável,
  na raiz) abre o banco **fora do `init` do `App`**: uma migração lenta mostra "Preparando seus dados…" em vez de uma
  abertura que o sistema mata antes de a tela de recuperação aparecer. Abre uma vez só (o SwiftData trava com dois
  containers), devolve o container a quem pede enquanto abre (`container()`, a rodada do segundo plano) e guarda o deep
  link que chega antes das abas existirem. Teste nunca toca no banco de verdade do simulador; `--seed` enche de
  exemplos.
- **`+Live`**: o analytics do CoreKit (`startAnalytics`: a chave do usuário, os motores, Firebase aqui, e
  `reportScreens(to:)`, ver Analytics), chamado antes de abrir o banco, e o container sobre o banco já aberto
  (`live(modelContainer:settings:options:)`). Banco que não abre nem chega aqui: nada é apagado nem recriado. É o único lugar que liga SDK e
  recurso real do aparelho. Com assunto de rede, monta também o monitor e o `NetworkService` e chama `startSync`.
- **`+Server`**: o que os assuntos online e meio a meio pedem além do `init`: `startSync` (o motor segue a rede),
  `registerBackgroundSync` (o segundo plano, chamado pelo `AppLauncher` antes de o banco abrir), `Connectivity` (o monitor como fluxo) e o `OfflineNetworkMonitor` do CoreKit no `--offline`. App só
  offline apaga o arquivo.
- **`+Preview`**: a mesma classe, com banco em memória, ajustes num domínio separado e limpo (`"preview"`),
  `NoopAnalyticsClient()` e, se pedido, dados de exemplo. Serve aos `#Preview`, ao `--uitests` e ao app hospedando
  os testes de unidade. Todo em `#if DEBUG`, fora do app da loja.
- **Núcleo**: as raízes (store, ajustes, analytics) e o `init` que as liga. O `+Live` e o `+Preview` chamam
  o mesmo `init`; por isso preview e testes rodam o código real do store.
- **Tema:** `.dsTheme(.default)` na raiz. O `DSTheme.default` já usa o `Color.accent` (o `Accent.colorset` do app
  substitui o do DSKit pelo nome) e aplica o `.tint`, que botões, toggles e links do SwiftUI leem; sem a chamada, eles
  ficam no azul do sistema (o asset se chama `Accent`, não `AccentColor`). Tema próprio (`DSTheme(...)`) só quando o
  app muda algo que o padrão não tem (o Homer tem `HomerTheme`); o `appName` do `DSTheme` não é lido por nenhum
  componente.

## Domínio: o negócio sem infraestrutura

`Domain/<Assunto>/` guarda os **modelos de negócio** e as **regras** deles, numa pasta do próprio app (nunca um pacote
à parte; decidido em 2026-11-17).

```
Domain/Items/
├── Item.swift        struct Item: Identifiable, Equatable, Sendable { id, title, note, createdAt }
└── ItemTitle.swift   a regra do título (ou métodos no próprio Item)
```

- **Modelo de negócio** é `struct` de valor (`Identifiable`, `Equatable`, `Sendable`). É o que o store entrega, o que
  as ViewModels guardam e o que a API (quando houver) também vira. É o ponto de encontro: a tela não sabe se o dado
  veio do banco ou da rede.
- **Regra** é cálculo: entra valor, sai valor. Fica junto do modelo do mesmo assunto, como tipo próprio (`ItemTitle`)
  ou método/extensão do modelo.
- Só importa `Foundation` (`CryptoKit` se precisar); não cita store, `@Model`, `ModelContext`, container, analytics,
  `UserDefaults`, `NotificationCenter`, `Date()` nem `Date.now` (o tempo entra por parâmetro). O teste de arquitetura
  garante.
- **O `@Model` não é o domínio.** Ele é o formato de guardar, preso ao SwiftData, e mora em `Data/` (no `SchemaV<n>`,
  que congela cada versão). Costuma espelhar um modelo de negócio, com o sufixo `Record` (`ItemRecord` ↔ `Item`), e
  sabe se converter: `ItemRecord(item)` e `record.item`, numa extensão em `Data/<Assunto>/`. Um `@Model` para cada
  modelo de negócio guardado, sempre, mesmo simples: uma regra só, sem exceção para lembrar.
- **App já publicado:** o nome da classe `@Model` é o nome da entidade no banco; renomear exige migração. Lá o
  `@Model` mantém o nome, e o modelo de negócio ganha outro (no Recibo Já, `DocumentRecord` é o `@Model` e
  `BillingDocument` o domínio).
- **Reuso num widget, App Intent ou Watch:** a pasta `Sources/Domain` entra também nos `sources` do outro alvo no
  `project.yml`. Sem pacote.
- **Android:** `domain/` (data classes e regras, Kotlin puro) no módulo `app`; a `@Entity` do Room fica em `data/` e
  converte para o modelo de negócio. A mesma regra no `ArchitectureTest`.

## Dados: o store é a fonte da verdade

O app tem banco local (SwiftData, versionado desde o `SchemaV1`). A tela não usa `@Query`, não vê `@Model` nem DTO e
não guarda a lista "dela": lê o store, que entrega modelos de negócio (`Item`).

- **O fluxo.** `store.values(of: .items) { leitura }` (no `ReferenceAppStore`, sobre o `AsyncStream.observing` do
  CoreKit) roda a leitura da ViewModel agora e de novo a cada gravação **do assunto**, descartando repetidos. A leitura
  usa as buscas do store, que já devolvem modelos de negócio (`store.items() -> [Item]`); a ViewModel monta um `State`
  ou um `…Row` só quando a tela precisa de algo diferente do modelo (texto formatado, campos juntados).
- **O assunto de um fluxo** (decisão 29). Cada assunto declara os tipos `@Model` que a tela dele lê, ao lado das
  escritas: `StoreSubject.items = StoreSubject(ItemRecord.self)` em `Store+Items.swift`. O `save()` olha o que o
  `context` vai gravar (inserido, mudado, apagado) e sobe um contador por tipo; o fluxo lê só os contadores do seu
  assunto. Quem grava não declara nada, então não há gravação esquecida; o risco que sobra é o assunto não listar um
  tipo que a leitura usa, e o teste do store grava cada tipo listado e confere. A ViewModel nomeia o assunto, nunca o
  `@Model`. `store.values { … }` sem assunto segue toda gravação (o contador `revision`): fica para leitura que cruza
  assuntos, nunca para tela de lista. Tela nenhuma lê os contadores.
- **A tela.** O `init` da ViewModel não lê nada, só guarda as dependências: o SwiftUI monta a ViewModel de novo a cada
  redesenho do pai e joga a nova fora, e uma leitura ali rodaria toda vez, dentro do `body` do pai (que passaria a
  observar o dado lido). O estado começa em "ainda não li" (`nil`, ou um caso `.notRead`), que a View desenha como
  nada, nunca como vazio nem spinner; a View tem só `.task { await viewModel.observe() }`, que traz o primeiro valor no
  quadro seguinte e segue o fluxo enquanto a tela está na pilha.
  Sair corta a leitura; voltar reabre o `.task`. Nada de `onFirstAppear` para carregar.
- **Formulário** (editor, folha): lê uma vez ao abrir, por valor, com `.task { viewModel.load() }` numa linha só, e a
  ViewModel ignora a segunda chamada (voltar de um seletor não apaga o digitado). O foco inicial é da View
  (`.onAppear`, uma vez).
- **Gravação.** Toda escrita passa pelo store e termina em `save()`, que devolve `Bool`. As escritas recebem e
  devolvem modelos de negócio e convertem por dentro (`create` devolve o `Item` ou `nil`; `update(_ item: Item)` e
  `delete(id:)` devolvem `Bool`). Salvar que falha desfaz o que ficou pela metade
  (`rollback`, para tentar de novo não duplicar), registra o erro no analytics e devolve `false`. **Quem avisa é a
  ViewModel que gravou**: `notice = .saveFailed`, e a View dela tem `.dsToast($viewModel.notice)`. A tela fica aberta
  com o que foi digitado. Nada de aviso global guardado no store e mostrado pela raiz. Evento de analytics só depois
  de gravar.
- **Organização de `Data/`:** na raiz, só pastas.
  - `Store/`: o banco. `ReferenceAppStore.swift` (salvar, o fluxo `values` e o `StoreSubject`), `Schema.swift` (versões congeladas e o
    `MigrationPlan`), `StoreFactory.swift` (onde o arquivo mora, abrir, conferir, em memória).
  - Uma pasta por assunto com **um arquivo**, `Store+<Assunto>.swift`: o `StoreSubject` do assunto, as buscas, as
    escritas e a conversão `<Nome>Record` ↔ modelo de negócio. Só ele vê os dois tipos. Divide-se quando passar de umas 300 linhas.
  - Dados de mentira (`--seed`, previews) não moram aqui: são o `seedSamples()` do `DependencyContainer+Preview.swift`,
    junto do container de mentira, em `#if DEBUG`.
  Tudo o que toca no `@Model` fica em `Data/`. Método que o mock dos testes sobrescreve fica declarado na classe (Swift não
  sobrescreve método de extensão).
- **Protocolo só onde há troca real**, nas duas plataformas: dublê em teste, mais de uma implementação, fronteira de
  rede, SDK, aparelho, ajustes; o resto é a classe concreta, testada sobre os dublês em volta. O store é a classe concreta: o mock dos testes é uma subclasse sobre um banco em
  memória com falha injetável. O analytics é o `AnalyticsClient` do CoreKit (`Analytics.shared` no app, `RecordingAnalyticsClient` nos testes).
- **Outro processo gravando** (widget, App Intent): escute também `.NSPersistentStoreRemoteChange` no store.
- **Dado de servidor:** ver "Os três jeitos de um assunto", logo abaixo. O banco desta seção é o jeito offline.
- **Android:** o mesmo desenho em `Flow`: o DAO do Room entrega o fluxo (`observeAll()`), o repositório o converte
  para o modelo de negócio (`ItemsRepository.items`, com `distinctUntilChanged`), e a ViewModel o combina com o que é
  dela (aviso, trava) por `stateInScreen`. Num assunto com carga, a carga idempotente vai no `onStart` do fluxo e na
  volta à tela (`TrackAppearance { viewModel.onAppear() }`). Nada de `LaunchedOnce` nem carga em `LaunchedEffect` da
  tela. Diferença de plataforma: o Room já avisa a cada gravação da tabela, então não há o `StoreSubject` do iOS.
- **Sem sinal manual de "mudou"** (`NotificationCenter`, closure, contador à mão): a tela vê a gravação pelo fluxo.

## Os três jeitos de um assunto

Cada assunto do app escolhe onde o dado mora, e **o app pode ter os três**. O esqueleto mostra um de cada, numa aba
cada: **Itens** (offline), **Feriados** (online, BrasilAPI) e **Bancos** (meio a meio, BrasilAPI).

| | Offline (Itens) | Online (Feriados) | Meio a meio, offline-first (Bancos) |
|---|---|---|---|
| Fonte da verdade | o banco do aparelho | o servidor | o servidor, com cópia completa no banco do aparelho |
| O que a tela lê | o banco (`store.values`) | o cache em memória (`repository.values`) | **o banco**, sempre (`repository.values`) |
| Sem internet | tudo funciona | o que já veio nesta sessão; o resto é erro com "Tentar de novo" | tudo funciona; gravações esperam na fila |
| Fechou o app | fica | some | fica |
| Gravar | no banco | servidor primeiro, depois o cache | no banco e na fila, na mesma transação; o motor envia depois |
| Peças | `ReferenceAppStore` | `KeyedResource`/`PagedResource` + `SessionCache` (CoreKit) | `SyncEngine` + `SyncSubject` + `Outbox` (CoreKitSync) |
| Fim de sessão | — | `sessionCaches.clear()` | `engine.reset()` (fila e cursor) + o app apaga os dados |
| Custo | baixo | médio | alto: fila, reenvio, conflito |

**Regra de escolha:** por assunto. Na dúvida, offline. Online quando o dado é do servidor e uma cópia velha não serve
(o feed, o perfil de outra pessoa, um feriado do ano). Meio a meio só com necessidade real, escrita no `DECISOES.md`
do app: o dado é do servidor **e** precisa funcionar sem internet e sobreviver a fechar o app (um catálogo usado em
campo, um app que coleta e envia depois).

**O que é igual nos três:** a tela e a ViewModel. O `init` da ViewModel não lê nada (o estado começa em "ainda não
li"), o `observe()` faz a carga idempotente (nada, `load(chave)` ou `syncIfStale()`) e depois `for await` no fluxo do
repositório. A carga se pede **uma vez, antes do laço**, nunca a cada valor do fluxo: o bloco pede de novo quando o
estado é `.failed`, então a própria falha vira um valor que pede de novo, e a tela aberta pergunta ao servidor sem
parar (o histórico da Integração do Homer, 21/11); a View tem só `.task { await viewModel.observe() }`. Puxar para atualizar e "Tentar de novo" chamam
`refresh()`, e o "Tentar de novo" passa por `SingleFlight`. Sair da tela corta a leitura, nunca a busca; voltar lê o
guardado sem requisição e só pede de novo o que falhou. Tela que relê de propósito ao voltar (dado que muda fora do
app) diz por quê, num comentário e no `CLAUDE.md` do app. A falha que a tela vê é o `ServerFailure` do app
(`.offline`, `.server`, em `Domain/Server/`), nunca um `URLError`; quem converte o erro da rede nele é o
`ServerFailure.map`, em `Data/Network/`. **Só `Data/` muda.**

### Online (Feriados)

- `Data/Holidays/HolidaysRepository.swift`: um `KeyedResource<Int, [Holiday], ServerFailure>` com o ano como chave,
  a chamada à rede e a conversão do DTO. É um `SessionCache` (`snapshot(_:)` + `clear()`), montado no container dentro
  de `sessionCaches.keep(...)`.
- O que o bloco garante (testado no CoreKit, não no app): uma busca por chave para quem pede junto, a busca sobrevive
  à tela, voltar não pede de novo, falha com nada na tela vira `.failed`, falha com dado na tela mantém o dado e devolve
  o erro para um aviso, uma busca cancelada volta ao status anterior (não vira erro nem fica carregando), gravação e
  `clear()` descartam resposta velha.
- O `mapError` é o `ServerFailure.map`: **devolve `nil` para cancelamento**, inclusive o `NetworkClientError.requestCancelled`
  do CoreKitNetwork, senão uma requisição cancelada vira erro na tela.
- Gravação num assunto online: servidor primeiro, depois `set` no cache; ação não repetível que estourou o tempo ou foi
  cancelada no ar faz `invalidate()` e relê; nunca remenda o cache nem reenvia. Lista paginada: `PagedResource`.

### Meio a meio (Bancos): o sync completo

O desenho é o do guia "offline-first" do Android e do Now in Android, igual nas duas plataformas (iOS: `CoreKitSync`;
Android: módulo `sync` do CoreKit-Android, sobre o WorkManager).

```
Tela ──lê──▶ Banco (fonte da verdade) ◀──apply── SyncEngine ──pull/push──▶ Servidor
  │                    ▲                              ▲
  └──grava──▶ registro + PendingChange (mesmo save) ──┘ pushPending()
```

- **O que o app escreve** (`Data/<Assunto>/`): um `SyncSubject` (`BanksSync`) com `pull(since:)` (devolve um
  `PullBatch`: as mudanças desde o cursor, ou a lista inteira, `.fullList`), `apply(_:keeping:state:)` (grava dados **e**
  `SyncState` num save só, então o cursor nunca anda sem os dados), `push(_:)` (o padrão recusa: assunto só de
  leitura) e `resetState()`. A fila (`Outbox`) é o `ReferenceAppStore` (`Data/Sync/Store+Sync.swift`) sobre a tabela
  `PendingChangeRecord` do schema do app; o estado é a `SyncStateRecord`. As tabelas são do app, para uma versão do
  CoreKit nunca mexer na migração de ninguém.
- **Onde o `apply` roda** (decisão 30): na thread principal, dentro do motor (a rede e o JSON já ficam fora dela). O
  `apply` atribui só o campo que mudou: um sync sem novidade não grava nada e não acorda a tela. Medido no simulador:
  300 registros, ~20 ms; 5 mil, ~230 ms no primeiro sync e ~50 ms num sync sem novidade; 20 mil, ~1 s. O teste
  `Store+BanksPerformanceTests` segura o limite; um assunto que espera milhares de registros (catálogo de campo) move
  as escritas para um `ModelActor` antes de nascer, com o `apply` `async` no CoreKit.
- **O que o motor garante** (testado no CoreKit, com dublês):
  - um sync por vez, e quem chama junto espera a mesma rodada;
  - **envia antes de ler**, da mais antiga para a mais nova;
  - cada mudança leva um id gerado no aparelho, chave de idempotência no servidor; uma falha no caminho conta a
    tentativa, mantém a fila em ordem, para a rodada e agenda outra com espera crescente (`SyncRetry`);
  - uma recusa de vez (`PushOutcome.rejected`) marca a mudança e **segura as seguintes do mesmo registro** até o app
    resolver (largar ou limpar a recusa);
  - conflito: com `ConflictPolicy.pendingWins` (padrão) a leitura não toca no registro com envio esperando, a mudança
    local vai primeiro e o servidor decide (a última gravação vence pela ordem do servidor); com `.serverWins` o
    servidor substitui e a fila do registro sai. Uma lista inteira apaga o que não traz, menos esses registros.
    Remoção local é lápide (`PendingChange.Kind.delete`; as leituras do app escondem o registro) até a confirmação;
  - `SyncStatus` observável: última sincronização, se está rodando, envios pendentes e recusados, última falha;
  - `reset()` no logout: fila e cursor saem, e uma rodada a caminho termina sem gravar.
- **Gravar** num assunto com envio: o store do app grava o registro e insere o `PendingChange` com `queue(_:)` **no
  mesmo save**; depois chama `engine.pushPending()`. Os Bancos só leem, então o esqueleto não grava; a fila tem testes
  em disco (`Store+SyncTests`: ordem, cada resultado salvo, e o que estava na fila continua lá quando o banco reabre).
- **Quando sincroniza:** ao abrir a tela se a cópia tem mais de 24 h (`BanksRepository.syncIfStale()`), ao puxar,
  quando a rede volta (`engine.follow(connectivity:)`, ligado no `startSync` do `+Server`), logo depois de uma gravação
  local (só o envio), e em segundo plano como extra.
- **A tela** lê o banco e o `SyncStatus` num fluxo só (`BanksRepository.values`): "Atualizado há 3 h", "Sem conexão:
  mostrando a cópia de 15/11", e, na primeira abertura sem internet, "Conecte-se à internet para baixar a lista". A
  busca é local (`BankSearch`, em `Domain/`).
- **Segundo plano no iOS:** `BackgroundSync.register(identifier:)` no `startSync` (`+Server`), que o `+Live` chama antes
  do fim da abertura. Precisa de duas chaves no `Info.plist` (no `project.yml`): `UIBackgroundModes` com `fetch` (a capability Background Modes,
  "Background fetch") e o id em `BGTaskSchedulerPermittedIdentifiers`. **Registrar um id que o plist não lista derruba o
  app**; por isso o CoreKit confere antes e, sem as chaves, não registra e só avisa no log. Não é garantido: o sistema
  decide quando (talvez nunca), o usuário desliga em Ajustes, o Modo Pouca Energia suspende; o desenho não depende
  dele. Para testar no simulador: pause no depurador e rode
  `e -l objc -- (void)[[BGTaskScheduler sharedScheduler] _simulateLaunchForTaskWithIdentifier:@"com.romulomga.referenceapp.sync"]`.
- **Segundo plano no Android:** nada no manifesto. O Worker é do app (o WorkManager cria pela classe): um
  `CoroutineWorker` que devolve `engine.runAsWork()`, agendado com `SyncWork.enqueuePeriodic`/`enqueueNow` (único por
  nome, só com rede, espera crescente) e cancelado com `SyncWork.cancel` no logout.
- **Riscos:** o envio só foi provado contra dublês (nenhum app tem servidor que aceite gravação ainda): o primeiro app
  com backend é o primeiro uso real, e vai encontrar o que o dublê não simula (formato de erro, ordem do servidor,
  idempotência de verdade). O segundo plano do iOS não é garantido. O schema ganha duas tabelas que todo assunto
  sincronizado divide.

### A rede

`NetworkService` do CoreKitNetwork, montado no `+Live` com o monitor de rede (`--offline` troca por um que diz "sem
rede"). Previews, `--uitests` e o app que hospeda os testes usam o `SampleNetwork` (respostas fixas, a mesma
decodificação), e nada sai do aparelho. Os testes usam o `NetworkServingMock` (`Tests/Mocks/`): resposta ou erro por
caminho e um portão para segurar uma requisição. `import CoreKitNetwork` só em `Data/` e `App/`.

## Sessão (app com conta)

O esqueleto não tem login; o app que tem segue isto, e o `ARQUITETURA.md` dele diz onde mora:

- Todo 401 leva ao logout central, num lugar só da composição; nenhuma tela trata 401.
- Um 401 que chega antes de a sessão ser restaurada não apaga a credencial guardada.
- O fim de sessão limpa todos os caches (`sessionCaches.clear()`) e faz `reset()` dos motores de sync.
- A tela pode ler quem está logado, e as telas de entrada e saída chamam login e logout; a **credencial** (o token, o
  Keychain) nunca chega a uma View ou ViewModel (decisão do dono, 20/11/2026): o que um link assinado precisa entra
  pelo `init`, montado na navegação. O teste de arquitetura do app ganha essa regra.
- **Sessão expirada não aparece na tela** (decisão do dono, 21/11/2026), nem como estado de erro, nem como aviso, nem
  numa leitura nem numa gravação: o logout central já leva à entrada, e a tela fica como estava (no esqueleto) até
  sair. A falha do app ganha o caso (`ServerFailure.sessionExpired`), e o filtro mora **num ponto só**: o `mapError`
  dos blocos de cache devolve `nil` para ela, como para o cancelamento, e o bloco volta o estado ao de antes em vez de
  guardar a falha (no Homer, `DomainError.screenFailure`). As gravações, que não passam pelo bloco, ignoram o caso no
  `catch`. Sem o ponto único, cada ViewModel teria de filtrar, e a quinta auditoria do Homer achou umas 15 que
  desenhavam o erro por um instante antes do logout. O teste de arquitetura do app pega um bloco de cache com outro
  `mapError`, e os testes das telas provam "sessão expirada: nada na tela" esperando o logout.

## Telas e ViewModels

- **Toda tela tem ViewModel**, mesmo a mais simples e a que a raiz mostra sem rota (`StoreRecoveryViewModel`: a
  conferência do arquivo entra pelo `init` como closure, e o texto do resultado é um `LocalizedStringResource`).
- **Toda ViewModel é montada em `Navigation/`**: no `Destination.resolve`, um caso por rota; a tela sem rota tem a sua
  função ao lado (`Destination.storeRecovery()`, sem container e sem caso no enum). Preview pode montar uma dentro de `#if DEBUG`. O teste de arquitetura
  barra `XViewModel(` em qualquer outro lugar.
- A View guarda a ViewModel em `@State`, com `init(viewModel: XViewModel)` e `State(wrappedValue: viewModel)`. O
  `init` da ViewModel não tem efeito colateral e não lê nada (nem banco, nem cache): o primeiro valor vem do
  `observe()`. Montar uma ViewModel custa algumas atribuições, e por isso a View não finge preguiça com `@autoclosure`.
- **Componente** (`DesignSystem/Components/`) recebe dados e closures: não lê coordinator, navigator nem dependência
  do ambiente, e não cita `@Model`.
- **O aviso é da ViewModel inteiro** (texto, estilo, ícone), e os testes dela o conferem: a View só o liga
  (`.dsToast(Bindable(viewModel).notice)`), nunca o copia para um `@State` seu; um componente recebe o aviso por
  `@Binding` ou avisa a tela por closure.
- **`DesignSystem/` só desenha:** Fototeca, contatos, localização, microfone e notificações são `Services/`,
  alcançados pela ViewModel da tela (o seletor do `PhotosUI` é uma view e pode). A View também não monta player nem
  gravador do app (`AudioPlayer(`), como não monta store nem serviço; o `AVPlayer` do sistema pode ser estado dela.
- **Android:** a `XRoute(viewModel: XViewModel, …)` coleta o estado (`collectAsStateWithLifecycle`) e liga o aviso
  (`NoticeEffect`); a `XScreen(state, …, onX = {})` só desenha, sem ViewModel, e é o que o preview e a captura usam.
  O estado da tela é um `StateFlow<XUiState>` montado por `stateInScreen` (o `stateIn` com
  `SharingStarted.WhileSubscribed(5_000)` do guia do Android e do Now in Android, com o nome do CoreKit-Android) a
  partir dos fluxos do repositório: o que é exclusivo (não lido, carregando, carregado, falha) é uma
  `sealed interface XContent` dentro do `data class XUiState`, e o que convive (o aviso, o "tentando de novo") é campo
  dele. Nenhum `MutableStateFlow` público, nenhum `stateIn` direto, nada de `SharingStarted.Eagerly`/`Lazily`. Os
  estados de exemplo de cada tela moram num `internal object XSamples` no arquivo dela.
- **Dado de mentira que vai ao Release** (o esqueleto que a tela desenha enquanto carrega, num `…Fixtures` ou `…Mock`
  de `Sources/`) nunca aponta para a rede: foto de exemplo é asset local ou `nil`.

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
4. **Plural e variação:** no catalog ("Vary by Plural"), nunca `if count == 1` no código nem um ramo no 1 cujo texto
   diz "1 …". Singular sem o número ("Excluir item" × "Excluir 3 itens") são duas frases de propósito, e um "1 segundo"
   fixo não é ramo.
5. **Nunca** texto de produto montado por concatenação de `String` nem `String(format:)` fora do catalog: é uma frase
   do catalog com as partes como argumento (`"Você: \(linha)"`), nunca um pedaço que termina em espaço ou dois-pontos
   nem um `+` ao lado de texto localizado.
6. **Texto que o catalog não enxerga:** ternário de dois literais atribuído a uma propriedade
   (`notice = offline ? "…" : "…"`, que é opcional) e literal dentro de tupla (`("Negado", .bad)`) são traduzidos
   quando o app roda, mas o Xcode só leva ao catalog o primeiro ramo, e o próximo build no Xcode apaga do catalog o
   resto. O texto passa por uma constante com tipo (`let message: LocalizedStringResource = offline ? "…" : "…"`) ou
   por um `switch` só dele; ternário no `return` de uma função que devolve `LocalizedStringResource` também serve. O
   teste de arquitetura barra os dois formatos.
7. **Ternário de dois textos dentro de `Text`** (`Text(vazio ? "Nenhum item" : "Itens")`) vira `String`, que o catalog
   nunca vê: o primeiro ramo vai como `LocalizedStringKey("…")`.

O teste de arquitetura barra 4, 5 e 7 linha a linha (um ternário em várias linhas escapa do 7).

**Preencher o catalog:** o `xcodebuild` pela linha de comando não grava no `.xcstrings`; ele se atualiza quando o app
compila no Xcode (ou pelo `StringCatalogEdit` do MCP do Xcode). Depois de mexer em texto, compile no Xcode e commite o
`.xcstrings`. Strings tipadas geradas do catalog (`Text(.chave)`, Xcode 26) só se o app tiver vários idiomas e
tradutores de fora: o custo é escrever cada chave no catalog antes de usar.

**Android: a língua da tela é fixa em pt-BR.** O `res/values/` do app é pt-BR, mas o padrão das bibliotecas (DSKit,
Material 3) é inglês, e num aparelho em inglês o Android leria o padrão delas no meio do app. Toda `Activity` chama
`useAppLocale()` (`core/locale/AppLocale.kt`) no `attachBaseContext`, depois do `super`: a tela passa a ler o
`values-pt-rBR` de cada biblioteca, e o `LocalConfiguration` do Compose (datas e números do DSKit) também. O
`localeFilters` (`pt-rBR`) tira do APK as outras línguas. Nada de copiar os textos de uma biblioteca para o app. O
teste de arquitetura pega a `Activity` que esquece; o `AppLocaleTest` lê o DSKit num aparelho em inglês.

## Ícones: `DesignSystem/Symbol.swift`

Todo SF Symbol do app tem um nome **pelo significado**, não pela aparência (`Symbol.add`, `Symbol.retry`,
`Symbol.itemsTab`), num lugar só: trocar o ícone de "adicionar" é uma linha, e o mesmo significado usa o mesmo ícone
em todo o app. `Symbol.all` lista todos para o `SymbolTests`, que confere que cada nome existe no sistema (um nome
errado não quebra nada, só some da tela). O teste de arquitetura barra `systemImage: "…"` e `systemName: "…"`
literais fora do `Symbol.swift`, e também um `Symbol` entregue como nome de imagem (`Image(Symbol.x)`,
`image: Symbol.x`): ele pede ao catálogo de assets uma imagem que não existe e não desenha nada (o botão de tocar a
mensagem de voz do Homer, 21/11); o certo é `Image(systemName: Symbol.x)`. Ícone novo entra no enum e no `all`.

## DI

- **iOS:** um container só, `DependencyContainer` (`App/DependencyContainer/`), raiz de composição. Nasce de poucas
  raízes (o store, os ajustes, o analytics). Duas fábricas da mesma classe,
  `live(modelContainer:settings:options:)` (sobre o banco já aberto) e `preview()`, e o `+Launch` escolhe (ver Composição). O `Destination.resolve` recebe o container e
  passa a cada ViewModel, pelo `init`, só o que ela usa; tela, store e serviço nunca veem o container (o teste de
  arquitetura só o deixa em `App/` e `Navigation/`). Sem singleton nem service locator.
- **Android:** Hilt pelo KSP, aplicado pelo convention plugin `referenceapp.hilt`; os `@Module` moram em `di/` (o
  teste de arquitetura barra o resto): `AppModule` (escopo do processo, relógio, ajustes, analytics, a caixa dos links
  de fora, o único que lê o `BuildConfig`), `DataModule` (banco, rede, repositórios, sync) e `LaunchOptions` (as flags de debug, lidas da intent
  só ali). Interface só onde há troca real (a mesma lista do iOS, em "Dados"); o resto é
  `class X @Inject constructor(...)`. A ViewModel recebe pelo construtor o que usa; a que precisa de um argumento da
  chave usa `@AssistedInject` com a fábrica (`hiltViewModel<XViewModel, XViewModel.Factory> { it.create(key.id) }`).
  Diferença de plataforma: o iOS tem um container com duas fábricas (live e preview); o Android não tem container de
  preview, porque o preview e a captura desenham a `XScreen` com um estado de exemplo, sem ViewModel.

## Navegação

O `Navigator` do CoreKitNavigation tem a navegação inteira; o app só declara as rotas e as telas.

- **`Destination`** (`Navigation/Destination.swift`) concentra tudo: todas as rotas do app num enum só (as abas são
  casos dele), um `DeepLinkDestination`, e a montagem de cada tela no `resolve`. Não há builder por feature; num app grande
  (o Homer), cada feature tem o seu enum de rotas em `Navigation/<Feature>Navigation.swift`, com `screen(_:)`, e o
  `Destination` tem um caso por feature. Cada rota diz:
  - **`tab`**: em qual aba ela mora (nil = a pilha de baixo, a do login num app com conta);
  - **`opensOnSelectedTab`** (padrão `false`): rota sem aba própria que abre na aba selecionada, e não na pilha de
    baixo: a tela que toda aba alcança (perfil, ajustes) num app com login, onde a pilha de baixo fica sob a capa;
  - **`presentation`**: como aparece (`.push`, `.sheet`, `.fullScreenCover`), no app e no deep link igual. A tela
    chama só `coordinator.navigate(to:)`, sem `type:`;
  - **`replacesStack`** (padrão `false`): abrir a rota troca a pilha inteira em vez de empilhar (a conversa do Homer);
  - **`init?(url:)`**: qual URL a abre (`referenceapp://item/<id>` e `referenceapp://item/new` abrem o editor; o esquema está
    em `CFBundleURLTypes` no `project.yml`);
  - **`routeName`**: o nome fixo da tela, sem dado (ids são UUID, nunca nome), lido pelo analytics e pelo crash
    reporter.
- **Toda tela nossa abre pela rota**, nunca por `.sheet`/`.fullScreenCover` local na tela ou na raiz (garantido: AT
  "screen opened outside the navigation"): é assim que a navegação relata a tela ao analytics e ao crash reporter, e que
  um link a alcança. A folha do sistema (compartilhar) é um modificador do `DesignSystem/`.
- **Rota que devolve um valor** (um seletor: cliente, item, assinatura, recorte de foto): quem abre passa o que fazer
  com a escolha, `coordinator.navigate(to: .itemPicker(excluding: id)) { (item: Item) in viewModel.copy(from: item) }`,
  e a tela aberta chama `coordinator.finish(with: item)`, que entrega e fecha a folha, a capa ou o push (CoreKit
  0.1.28). A rota é um valor e não carrega a closure: o `Coordinator` a guarda, ligada à rota, e a esquece quando a
  tela fecha de outro jeito (arrastar, voltar, link). Entrega uma vez; fechar sem escolher não chama ninguém. O que a
  tela precisa para abrir (a imagem a recortar) vai no caso da rota. A ViewModel de quem abriu recebe o valor num
  método (`copy(from:)`, `apply(_:)`) e não grava nada até o Salvar.
- **`Destination.resolve(_:dependencies:)`** monta cada tela a partir da rota: cria a ViewModel com o que ela usa do
  container e a entrega à View. A tela sem rota tem a sua função ao lado (`Destination.storeRecovery()`).
- **Quando o `Destination` crescer demais** (passou de umas 30 rotas, ou o `resolve` ficou difícil de ler): cada
  feature ganha o seu enum de rotas com uma função `screen(_ dependencies:)` que monta as telas dela, em
  `Navigation/<Feature>Navigation.swift`, e o `Destination` fica com um caso por feature
  (`case item(ItemRoute)`, e no `resolve`, `case .item(let route): route.screen(dependencies)`). A raiz da aba vira
  um caso do enum da feature. Não se cria um tipo "builder" à parte: quem monta a tela é a própria rota. Num app
  grande (o Homer) esse é o formato desde o início.
- **`MainTabView`** (`Navigation/`) é a casca das abas: navegação, não tela (sem ViewModel, sem regra). Recebe o
  container da raiz (`MainTabView(dependencies:)`), tem o `Navigator` em `@State` (app sem login; com login, veja
  abaixo) e um `NavigationTab` por aba dentro do `TabNavigationRoot(navigator)`, e cada aba pede as telas ao `Destination.resolve`. Sem genérico, sem closure,
  sem tipo intermediário entre a raiz e as abas. Por morar em `Navigation/`, pode ter o container. Cada aba ganha a sua pilha (`Coordinator`) na primeira vez que aparece; a casca não declara um
  coordinator por aba.
- **Contador na aba** (o número vermelho): é regra, então é de uma ViewModel, a `TabBadgesViewModel`
  (`Features/TabBadges/`), montada pelo `Destination.tabBadges(dependencies:)`. A casca a guarda em `@State`, segue o
  fluxo dela num `.task { await badges.observe() }` e só desenha: `.badge(badges.items)` em cada `NavigationTab`. Zero
  não mostra nada. A ViewModel segue só os assuntos que conta (`store.values(of:)`) e tem o teste dela; a casca nunca
  lê o store nem um fluxo (o teste de arquitetura barra). Conte o que pede atenção (o que vence hoje, o que atrasou),
  nunca o total de uma lista. No Android, a mesma ViewModel e um `BadgedBox` no item da barra de navegação.
- **Onde o `Navigator` mora: um só, no ponto mais alto que vive o app inteiro.** App sem login: `@State` da
  `MainTabView`, que é a raiz. **App com login: `@State` da raiz (a `RootView`), nunca da `MainTabView`.** A casca das
  abas nasce a cada login e some no logout: um `Navigator` nela não enxerga o link que chega antes do login, não é
  zerado pelo laço da sessão da raiz e obriga um caminho à parte da raiz até ela (o antigo `pendingDestination`
  do Homer). A raiz passa `navigator.root` ao `NavigationHost` da entrada, põe o `Navigator` no ambiente
  (`.environment(navigator)`), e a `MainTabView`, as abas e as telas da capa o leem de lá. Tela que precisa trocar de
  aba (o editor do Homer abrindo o post publicado) lê o `Navigator` do ambiente; a ViewModel devolve a rota e não o
  segura. Erro já cometido na migração do Homer (18/11): o `Navigator` foi para a `MainTabView` copiando o esqueleto,
  que não tem login.
- **Deep link:** `.onOpenURL { navigator.open($0) }`. O `Navigator` troca de aba, fecha folha ou cover aberta na pilha,
  e leva a rota do jeito que ela diz: a própria aba volta à raiz, a tela que já está no topo fica, `replacesStack`
  troca a pilha, o resto aparece pela `presentation`. Depois de trocar de aba ou fechar uma folha, a rota entra no
  turno seguinte (a troca e o push no mesmo quadro perdiam o push). A gramática da URL e SDKs de link (Branch, Airship) ficam no
  app; segurar, descartar, consumir uma vez e decidir a pilha ficam no CoreKit.
- **App com login** (o ReferenceApp não tem; o Homer é o exemplo): a pilha de baixo (`navigator.root`) é a entrada (login, cadastro,
  senha), e as abas abrem por cima numa `fullScreenCover` ao logar, herdando o mesmo `Navigator` pelo ambiente.
  `navigator.holdLinks(until: { sessão restaurada e sem tela de atualização })` segura os links das abas até poder
  abrir (eles esperam em `heldLink` e abrem sozinhos quando a condição muda); `discardHeldLink()` quando a sessão
  acaba. Se o app tem links que não são rota (Branch, página web, ferramenta com o id do usuário), a espera fica na
  URL, uma só para todos os tipos (o `pendingURL` do Homer), e o `holdLinks` não entra. O laço da sessão na raiz sobe a capa no login e zera as abas (`navigator.reset()`) depois
  que a cover do logout fecha (no Homer, o `SessionNavigation`; o `SessionObserver` que o CoreKit tinha para isso saiu
  em `3439464`, porque só o Homer o usava). Menu lateral do
  iPad: cada seção é uma "aba" do mesmo `Navigator`.
- A tela navega pelo `Coordinator` da sua pilha, no ambiente (`@Environment(AppCoordinator.self)`); componente nunca
  lê coordinator nem navigator.
- **Android:** Navigation 3 com o `Navigator` do CoreKit-Android, que é a receita do Now in Android
  (`rememberNavigationState`, uma pilha por aba, `toEntries`) com o que os apps precisaram a mais (a chave igual à do
  topo é ignorada, `popToRoot`, `replaceStack`, `beforeRemove`). Diferença do NiA: o voltar da aba vai à aba de
  início, como no iPhone, e não ao histórico das abas.
  - `feature/<x>/navigation/<X>Navigation.kt` tem a `sealed interface XKey : NavKey` (`@Serializable`, só ids) e
    `EntryProviderScope<NavKey>.xEntries(navigator)`, que monta cada ViewModel (`hiltViewModel()`) e passa callbacks à
    `XRoute`. A tela nunca recebe o `Navigator`; a chave nunca é declarada fora de `navigation/` e de `app/` (o teste
    de arquitetura barra os dois). É o par `feature:x:api`/`feature:x:impl` do NiA num pacote só; os módulos só
    entram com gatilho medido (decisão 41).
  - `app/TopLevelDestination` é o `enum` das abas (a chave da raiz, o rótulo, o ícone); `app/MainTabs` é a casca
    (o `DSNavigationScaffold` do DSKit-Android, os contadores da `TabBadgesViewModel`, a tela à vista relatada pelo
    `ReportVisibleRoute(navigator) { screenName(it) }` do CoreKit-Android, com o nome de `ScreenNames`, e os links
    pelo `ReceiveDeepLinks`). O `AppStartup` liga o `NavigationDiagnostics.observe { analytics.screen(it) }` uma vez
    na abertura, como o `reportScreens(to:)` do iOS. `app/AppRoot` escolhe entre abertura, abas e recuperação.
  - **Deep link:** a caixa é o `DeepLinkInbox` do CoreKit-Android, uma por app (`AppModule.links()`, com o parser de
    cada assunto: `ItemLinks.keyFor`). A `MainActivity` entrega o `dataString` da intent (`if (savedInstanceState ==
    null)` no `onCreate`, e sempre no `onNewIntent`); o link espera na caixa enquanto o banco abre, e a casca o abre
    uma vez com `ReceiveDeepLinks(links) { navigator.open(it) }`. Onde ele cai é da chave, que implementa
    `NavigableKey` (`tab`, `replacesStack`, `presentation`, `opensOnSelectedTab`): a `ItemEditorKey` vai à aba Itens,
    sobre a raiz. Um app com sessão segura a caixa com `holdLinks(until = …)` e a esvazia no logout
    (`discardHeldLink()`).

## Analytics (Firebase, e o que mais o app usar)

O envio é do **CoreKit** (`CoreKitAnalytics` + um motor por serviço: `CoreKitFirebase`, `CoreKitMixpanel`); o app
guarda só a lista de eventos. Não há protocolo, classe nem espião de analytics no app.

- **Onde liga:** `DependencyContainer+Live.swift`, e só ali, nesta ordem:
  ```swift
  Analytics.setCollectionEnabled(settings.analyticsEnabled)          // a escolha salva do usuário
  Analytics.start(engines: [.firebase()], policy: .storeBuildsOnly)  // os serviços deste app
  reportScreens(to: Analytics.shared)                                // as telas, pela navegação
  ```
  Firebase Analytics + Crashlytics aqui; Mixpanel seria `.mixpanel(token:)` na mesma lista, e cada chamada vai a todos
  os motores. Loja e TestFlight coletam; debug só com `--analytics-debug`; `--uitests` e testes nunca.
- **Quem usa** recebe `analytics: any AnalyticsClient` pelo `init` (o container passa `Analytics.shared`; o preview,
  `NoopAnalyticsClient()`) e chama `analytics.log(.itemCreated(hasNote:))`. Ninguém importa Firebase nem Mixpanel.
- **Eventos:** a lista fechada `enum AppEvent` (`Services/Analytics/AppEvent.swift`), com o `log(_ event:)` que a
  envia. Parâmetros só contagens e chaves: nunca nome, texto digitado, endereço, coordenada nem nada que identifique
  alguém, em evento, parâmetro, chave de crash (`setCrashKey`), trilha (`addBreadcrumb`) ou erro do Crashlytics. Evento só depois de gravar. Identidade de usuário (`identify` do Mixpanel) não existe no `AnalyticsClient`;
  se um app precisar, é decisão escrita no `CLAUDE.md` dele.
- **Crash reporter e telemetria sem identidade:** nem o id do usuário (`setUserID` do Crashlytics, `SentrySDK.setUser`
  do Sentry), nem atributo `enduser.*` num span, nem a foto ou o link dela numa trilha; um erro deixa de ligar a uma
  pessoa, e esse é o custo aceito (Homer, 21/11). URL com dado pessoal (telefone, e-mail, código) não vai crua a span
  nem trilha: passa pela máscara do app.
- **Erros:** `analytics.recordError(error, context:)`; o CoreKit manda só o domínio e o código, nunca a mensagem.
- **A chave dos Ajustes** ("Enviar estatísticas de uso e falhas"): `AppSettings.analyticsEnabled` guarda a escolha, e a
  `SettingsViewModel` chama `analytics.setCollectionEnabled(_:)`, que para ou retoma **todos** os motores (Firebase,
  Crashlytics, Mixpanel) de uma vez. Desligada na abertura, nada sai do aparelho.
- **Telas:** chegam sozinhas pela navegação. `reportScreens(to:)` liga o `NavigationDiagnostics` do CoreKit (ele relata
  cada rota visível: aba, push, folha, cover) a `analytics.screen`, com o `routeName`. Nenhuma tela se relata (nada de
  `.screenView("…")` nem rastreador no ambiente). A tela sem rota (recuperação do banco) não aparece. O relato
  automático de tela do Firebase fica desligado (`FirebaseAutomaticScreenReportingEnabled: false`).
- O `NavigationDiagnostics` guarda **um** observador. App com crash reporter que também o lê (o Sentry do Homer) liga
  os dois num observador só.
- **Testes:** o `RecordingAnalyticsClient` do CoreKitTesting (`events`, `screens`, `errors`, `collectionEnabled`); o
  mock do store recebe um e o expõe em `recorded`.

## Projeto

- **iOS:** XcodeGen (`project.yml`; o `.xcodeproj` é gerado, fica fora do git e não se edita; só o `Package.resolved`
  dele vai para o git, porque trava as versões dos pacotes; decisão 51), Swift 6 com concorrência estrita (`complete`),
  iOS 17, String Catalog. Publicação por fastlane (lanes no `CLAUDE.md`), sempre à mão, nunca pelo CI.
  - **Branches (GitHub flow):** a `main` está sempre pronta para a loja e só recebe PR com o CI verde (o
    plano grátis não tem branch protection em repositório privado: a regra é do processo); todo trabalho é uma branch curta (`feat/…`, `fix/…`, `chore/…`) que nasce da `main` e é apagada no
    merge. Sem `develop` nem `release/*`. O build sai de uma árvore limpa com o commit já no GitHub, e o fastlane marca
    o commit: `v<versão>+<build>` em cada build que sobe ao TestFlight (nunca se move) e `v<versão>` no build mandado
    para revisão (passa para o build novo quando a versão volta da rejeição). Correção de uma versão da loja com a
    `main` já à frente: branch a partir da tag, envio dela e merge na `main`.
  - **CI:** GitHub Actions num runner self-hosted (um Mac à parte do de trabalho; decisão 50). O `ci.yml` roda
    em todo PR e pelo botão: regras de arquitetura, SwiftLint `--strict` com a baseline e os testes de unidade. O
    `heavy.yml` ("Pesado") só pelo botão: os testes de UI e depois a mutação nos arquivos mudados contra a main, nunca
    os dois juntos. O simulador é o "ReferenceApp CI", criado no runtime mais novo se faltar e desligado no fim
    (`Scripts/ci_simulator.py`). Sem segredos: os testes sobem no container de preview. Depois do `xcodegen`, o CI
    resolve os pacotes só pelo `Package.resolved` e falha se ele não atende ao `project.yml` ou se a resolução o muda.
    O CI não deixa processo vivo no runner (decisão 56): todo job termina, mesmo com falha ou cancelado, com
    `python3 Scripts/ci_simulator.py down`, que encerra os processos do job (pelo `RUNNER_TRACKING_ID` ou pela pasta de
    trabalho), desliga os simuladores do job, apaga os clones e diz no log o que ficou.
- **Android:** Gradle com Kotlin DSL, JDK 21, minSdk 30, Kotlin e AGP iguais aos do DSKit-Android e do
  CoreKit-Android (entram por `includeBuild`, como submódulos numa tag, e o AGP não aceita duas versões no mesmo
  build). Os passos do Now in Android (decisões 37 a 41):
  - **Convention plugins** em `build-logic/convention` (`referenceapp.android.application`, `.android.library`,
    `.android.test`, `.jvm.library`, `.compose`, `.hilt`, `.ktlint`, `.lint`, `.roborazzi`, `.baselineprofile`). O
    `build.gradle.kts` de um módulo só aplica plugins e declara o que é dele (namespace, applicationId, build types,
    dependências). Nada de `buildSrc` nem de script aplicado com `apply(from = …)`.
  - **Versões** só em `gradle/libs.versions.toml`, com as do `build-logic` e os ids dos convention plugins. A
    biblioteca pede uma faixa da minor (`"[1.13.0,1.14)"`, o `minorVersion` do iOS), e o que compila é o lock
    (`<módulo>/gradle.lockfile`, no git), como o `Package.resolved`; a faixa nunca pega pré-lançamento, e a compilação
    segue a versão da execução. Ficam exatos AGP, Kotlin e KSP (iguais aos dos submódulos), os plugins e o que anda com
    eles, e o BOM do Compose. O DSKit-Android e o CoreKit-Android têm a faixa no catálogo e a tag do submódulo como
    lock. `python3 scripts/libs.py update` leva tudo à versão mais nova da faixa; o CI confere com o `check`
    (decisão 53).
  - **ktlint** pelo plugin `.ktlint` (entra no `check`; `ktlintFormat` corrige; na raiz, confere o `build-logic/` e
    os `.kts`); **Android Lint** com avisos como erro
    pelo `.lint` (`checkDependencies`, SARIF), com as regras do DSKit-Android vindas no AAR. Sem Detekt nem Spotless.
  - **Capturas** pelo `.roborazzi` (ver Testes) e **baseline profile** pelo `.baselineprofile`: o `:benchmarks`
    (`com.android.test`) tem um gerador para a abertura e um por aba, e as medições (abertura a frio, troca de aba).
    O perfil gerado fica no git em `app/src/release/generated/baselineProfiles/`, regenerado num aparelho de verdade
    antes de cada versão de loja (`./gradlew :app:generateReleaseBaselineProfile`). As variantes do plugin
    (`nonMinifiedRelease`, `benchmarkRelease`) copiam o release, não são depuráveis e têm `applicationIdSuffix =
    ".benchmark"`, para nunca substituírem o app de loja no aparelho.
  - **Publicação** por fastlane (lanes no `CLAUDE.md`), sempre à mão, nunca pelo CI, com o mesmo GitHub flow e as
    mesmas tags do iOS. O `build` gera o bundle assinado com a chave de upload (version code = o maior da Play + 1)
    de uma árvore limpa com o commit no GitHub; o `upload` o sobe ao teste interno e marca `v<versão>+<build>`; o
    `release` promove esse build à produção, que vai à revisão, e marca `v<versão>`. Aprovada, a versão espera o dono
    publicar, como no iOS: a "Publicação gerenciada" do Play Console fica ligada em todo app.
  - **CI:** o mesmo runner self-hosted (decisão 50). O `ci.yml`: `:build-logic:convention:check`,
    `:architecture:test`, `ktlint`, `:app:lintDebug` e `:app:testDebugUnitTest -Proborazzi.test.verify=false` (o ATF
    vale; a comparação de pixel fica no "Pesado" e no Mac do dono). O `heavy.yml`: o `verifyRoborazziDebug` e depois
    a mutação nos arquivos mudados contra a main, com o mesmo orçamento e a mesma caixa do iOS. O build cache e as
    dependências moram no `~/.gradle`, fora do checkout, e o Gradle trava o acesso de dois runners no mesmo Mac. O
    perfil nunca é gerado no CI (é do aparelho de verdade). O CI não deixa processo vivo no runner (decisão 56): os
    dois workflows rodam sem daemon do Gradle (`GRADLE_OPTS: "-Dorg.gradle.daemon=false"`) e cada job termina, mesmo
    com falha ou cancelado, com `scripts/ci_stop_daemons.sh`, que encerra só os processos `java` do job (pelo
    `RUNNER_TRACKING_ID` no ambiente) e diz no log o que ficou; o `gradle.properties` mantém o daemon no Mac do dono.

## Mapa das pastas (iOS)

```
reference-app-ios/
└── App/                            projeto XcodeGen (`project.yml`; o .xcodeproj é gerado, fora do git)
    ├── Sources/App                 só a raiz: ReferenceAppApp, RootView e DependencyContainer/ (núcleo, +Live, +Server,
    │                               +Preview, +Launch); nenhuma tela além da RootView (o teste de arquitetura barra)
    ├── Sources/Navigation          Destination (as rotas, o resolve que monta cada tela, storeRecovery(), tabBadges()) e
    │                               MainTabView (a casca das abas, que só desenha os contadores); só aqui se monta
    │                               ViewModel. App grande: + Navigation/<Feature>Navigation
    ├── Sources/Features            <Feature>/<Tela>View + <Tela>ViewModel (feature de uma tela: Holidays, Banks, Settings,
    │                               StoreRecovery; TabBadges só tem a ViewModel dos contadores) ou <Feature>/<Tela>/ (duas ou mais: Items/ItemList, Items/ItemEditor);
    │                               só telas, cada uma com ViewModel
    ├── Sources/Domain              <Assunto>/: modelos de negócio (Item, Holiday, Bank), regras (ItemTitle, BankSearch)
    │                               e o erro que a tela vê (Server/ServerFailure); só Foundation
    ├── Sources/DesignSystem        o visual que não é tela: Symbol (ícones), Notices (avisos comuns) e Components/
    │                               (views de duas telas ou mais); só o que se justifica (ver "Extensões")
    ├── Sources/Data                Store/ (ReferenceAppStore, Schema, StoreFactory), Items/Store+Items (offline),
    │                               Holidays/HolidaysRepository (online), Banks/ (Store+Banks, BanksSync, BanksRepository:
    │                               meio a meio), Sync/Store+Sync (a fila e o estado do sync), Network/ (ServerFailure+Map,
    │                               BrasilAPI + SampleNetwork); só pastas na raiz; não importa SwiftUI, DSKit nem UIKit
    ├── Sources/Services            Analytics/AppEvent (a lista fechada de eventos; o envio é do CoreKit) e
    │                               Settings/AppSettings (as preferências, sobre o UserDefaults)
    ├── Shared/A11y                 identificadores de acessibilidade (compilados no app e nos UI tests)
    ├── Resources                   Localizable.xcstrings (String Catalog), Assets (Accent, OnAccent, AppIcon)
    ├── Tests                       espelha Sources: App/, Navigation/, Features/, Data/, Domain/, DesignSystem/;
    │                               mais Mocks/ (só dublês)
    └── UITests                     XCUITest
Tools/ArchitectureRules/        o teste de arquitetura: pacote de macOS (`swift test`, segundos, sem compilar o app)
```

Pastas proibidas em `Sources/`: `Views/`, `ViewModels/`, `Core/`, `Utils/`, `Helpers/`, `Extensions/` (o teste de
arquitetura falha se aparecerem). `Shared/` é só o que o app e os UI tests compilam juntos.

## Mapa das pastas (Android)

```
reference-app-android/
├── settings.gradle.kts             includeBuild("build-logic"), os submódulos DSKit-Android e CoreKit-Android, :app e :benchmarks
├── gradle/libs.versions.toml       todas as versões, as dependências do build-logic e os ids dos convention plugins
├── build-logic/convention/         os convention plugins (referenceapp.*): SDKs, Java, Compose, Hilt, ktlint, lint,
│                                   Roborazzi, baseline profile; nada de buildSrc
├── DSKit-Android/, CoreKit-Android/   submódulos numa tag (os pacotes SPM do iOS)
├── app/
│   ├── build.gradle.kts            só plugins e o que é do app (namespace, applicationId, build types, dependências)
│   ├── screenshots/                as capturas do Roborazzi (<Tela>_<estado>_<modo>.png), no git
│   ├── schemas/                    os esquemas do Room, por versão
│   └── src/
│       ├── main/kotlin/<pacote>/
│       │   ├── app/                Application, MainActivity, AppRoot (abertura, abas ou recuperação), MainTabs (a
│       │   │                       casca), TopLevelDestination (as abas), ScreenNames, o Worker do sync
│       │   ├── feature/<x>/        <Tela>Screen.kt (XRoute + XScreen + os composables privados + XSamples) e
│       │   │                       <Tela>ViewModel.kt; <x>/<tela>/ quando a feature tem duas telas ou mais
│       │   ├── feature/<x>/navigation/  <X>Navigation.kt: sealed interface XKey : NavKey e as entradas (xEntries)
│       │   ├── domain/<assunto>/   modelos de negócio e regras (Kotlin puro)
│       │   ├── data/               store/ (AppDatabase, StoreLauncher), <assunto>/ (@Entity, DAO, repositório),
│       │   │                       network/ (BrasilApi, ServerFailures), sync/ (a fila e os registros do sync)
│       │   ├── designsystem/       AppTheme, AppIcons, Notice (avisos comuns); só o que se justifica
│       │   ├── core/<assunto>/     sistema e terceiros: settings/ (AppSettings), analytics/ (AppEvent), coroutines/
│       │   └── di/                 módulos do Hilt e LaunchOptions (as flags de debug)
│       ├── main/res/values/        strings.xml (só pt-BR)
│       ├── release/generated/baselineProfiles/   o perfil gerado no aparelho (baseline-prof.txt, startup-prof.txt), no git
│       └── test/kotlin/<pacote>/   espelha main: app/, feature/, data/, domain/; mais support/ (só dublês)
├── architecture/                   o teste de arquitetura (ArchitectureTest, BuildFilesTest, NewRulesTest com o Konsist):
│                                   módulo JVM que lê app/src como arquivos, sem compilar o app
└── benchmarks/                     com.android.test contra o :app: baselineprofile/ (um gerador da abertura e um por
                                    aba), startup/ (StartupBenchmark), tabs/ (TabSwitchBenchmark)
```

Pacotes proibidos em `main`: `views/`, `viewmodels/`, `screens/`, `utils/`, `helpers/`, `extensions/`, `managers/`,
`repositories/`, e `components/` dentro de uma feature. Diferença de plataforma: o iOS chama de `Services/` o que o
Android chama de `core/`, e de `Navigation/` o que o Android divide entre `feature/<x>/navigation/` e `app/`.

## Uma ação de ponta a ponta: "Salvar item"

1. `ItemEditorView` chama `viewModel.save()` no botão Salvar.
2. `ItemEditorViewModel.save()` confere a trava `isClosing` e a regra do domínio (`ItemTitle.isValid`), e chama
   `store.createItem(...)` (`Data/Items/Store+Items.swift`), que normaliza o título pelo `ItemTitle`, cria o
   `ItemRecord` e devolve o `Item`.
3. `ReferenceAppStore.save()` grava e sobe o contador do `ItemRecord` (e o `revision`); se falhar, desfaz, registra o erro e devolve `false`; a
   ViewModel põe `notice = .saveFailed`, o toast aparece na folha e ela fica aberta com o texto.
4. Gravou: o evento `item_created` vai para o analytics.
5. A lista, aberta por baixo, segue `store.values(of: .items)`: a gravação de um item roda de novo a leitura dela e a
   linha aparece (a de Bancos, aberta noutra aba, não relê). Ninguém avisa a lista.
6. `save()` devolveu `true`: a folha fecha.
7. Testes: `Store+ItemsTests` (normalização, evento só depois de gravar), `ReferenceAppStoreTests` (falha que desfaz e
   registra, o fluxo que leva a gravação), `ItemEditorViewModelTests` (trava, validação, folha aberta e aviso na
   falha) e `ItemListViewModelTests` (nada lido antes do `observe()`, o fluxo, linha que não apagou fica e avisa, a ViewModel
   solta ao sair).

## Toque duplo (`SingleFlight`)

Toda ação assíncrona que grava, envia, apaga, abre ou pergunta passa por um `SingleFlight` do CoreKit
(`KeyedSingleFlight` para ação de linha), e o botão lê `isRunning`; nada de `isSaving` escrito à mão. A ViewModel que
usa tem o teste "dois toques, uma chamada". O Salvar síncrono que fecha a folha tem a trava de mão única `isClosing`
na ViewModel (depois de um salvar que deu certo, o segundo é ignorado; um que falhou pode ser tentado de novo). O
primeiro `SingleFlight` do esqueleto é o "Tentar de novo" de Feriados e Bancos (`retrying` na ViewModel; o botão lê
`viewModel.retrying.isRunning`).

- **Todo `retry…()` e `refresh…()` assíncrono de ViewModel** roda no `SingleFlight` ou entrega a um que roda
  (`retry()` chama `refresh()`, e o `refresh()` está no voo): o puxar para atualizar e o botão dividem a trava. O teste
  de arquitetura procura pelo prefixo do nome, não só `retry()`.
- **O teste "dois toques" segura o pedido no portão do dublê** (`network.hold()`, espera `waitingCount == 1`, segundo
  toque, `release()`), nunca com um atraso: com atraso, o teste passa mesmo sem trava quando a máquina é lenta. E o
  dublê cancela como a rede (`NetworkClientError.requestCancelled`), para o teste de sair ver o que o app vê.

## Onde pôr uma coisa nova

| Coisa nova | iOS | Android |
|---|---|---|
| Tela | `Features/<Feature>/<Tela>View.swift` + `<Tela>ViewModel.swift` (a feature ganha uma subpasta por tela quando passa a ter duas: `Features/<Feature>/<Tela>/`); o caso no `Destination` (com `tab`, `presentation` e `routeName`) e no `resolve` | `feature/<x>/<Tela>Screen.kt` (`XRoute` + `XScreen` + `XSamples`) + `<Tela>ViewModel.kt` (subpasta `<tela>/` com duas telas ou mais), a chave e a entrada em `navigation/`, o nome em `ScreenNames`, e a captura (linha abaixo) |
| Captura de uma tela | — (o iOS não tem capturas; os fluxos ficam no XCUITest) | `test/.../feature/<x>/<Tela>ScreenshotTest.kt`, um `@Test` por estado de `XSamples` com `screenshot("<Tela>_<estado>") { XScreen(...) }`; gravar com `recordRoborazziDebug` e commitar os PNG de `app/screenshots/` |
| Aba nova | um `NavigationTab` na `MainTabView` e o `tab` das rotas | um caso no `TopLevelDestination`, as entradas na `MainTabs` e um `<Aba>BaselineProfile` em `benchmarks/.../baselineprofile/`; regerar o perfil |
| Caminho novo que precisa ser rápido | — | um gerador em `benchmarks/.../baselineprofile/` (e uma medição, se for para comparar), e regerar o perfil no aparelho |
| Tela que a raiz mostra sem rota | `Features/<F>/` com ViewModel; uma função estática no `Destination` que a monta | `feature/<x>/` |
| Folha ou cover | a `presentation` da rota; a tela chama `navigate(to:)` sem `type:`; nunca `.sheet` local | a entrada |
| Seletor (tela que devolve um valor) | a rota (`.itemPicker`), quem abre usa `navigate(to:) { (valor: T) in … }` e a tela chama `coordinator.finish(with:)` | o gêmeo do CoreKit-Android, a definir na sessão de lá (DECISOES 49) |
| Deep link | `init?(url:)` do `Destination` + teste em `Tests/Navigation/DestinationTests.swift`; o esquema em `CFBundleURLTypes` do `project.yml` | `ItemLinks` em `navigation/`, a chave como `NavigableKey` (`tab`, `replacesStack`) e o parser na caixa do `AppModule`; teste em `app/DeepLinksTest.kt` |
| Subview de uma tela só | `private` no arquivo da View da tela: um arquivo de View por tela, mesmo que fique grande | composable `private` no arquivo da tela |
| View usada por duas telas | `DesignSystem/Components/<Nome>.swift`, recebendo valores e closures | `designsystem/` (o esqueleto ainda não tem uma), recebendo valores e callbacks |
| Ícone (SF Symbol) | um nome por significado em `DesignSystem/Symbol.swift` e em `Symbol.all` | um nome por significado em `designsystem/AppIcons.kt` (do `DSIcons`, ou o caminho do Material Symbols desenhado ali) |
| Aviso comum, modificador | `DesignSystem/` (`Notices.swift`), só se a extensão se justificar (ver Extensões); de todo app, no DSKit | `designsystem/Notice.kt` (`Notices`) |
| Aviso de uma tela | `notice` na ViewModel + `.dsToast($viewModel.notice)` na View | `notice` no `XUiState` + `NoticeEffect(state.notice, snackbar, viewModel::noticeShown)` na `XRoute` |
| Texto fixo | literal na View; o catalog traduz | `strings.xml` |
| Texto que depende de decisão | `LocalizedStringResource` na ViewModel, testado ali | `StringRes` na ViewModel |
| Plural | "Vary by Plural" no catalog | `plurals` |
| Modelo de negócio | `Domain/<Assunto>/<Nome>.swift` (`struct`); se for guardado, o `@Model` `<Nome>Record` no `Schema` e a conversão em `Data/<Assunto>/` | `domain/<assunto>/` + `@Entity` em `data/` |
| Regra que só calcula, ou repetida em duas telas | `Domain/<Assunto>/` + teste em `Tests/Domain/<Assunto>/` | `domain/` + JUnit |
| Extensão de um tipo do sistema | junto de quem usa; de dois ou mais, na pasta que combina com ela | idem |
| Escrita ou busca no banco | `Data/<Assunto>/Store+<Assunto>.swift`, recebendo e devolvendo modelos de negócio e dizendo se deu certo (declarada na classe se o mock a sobrescreve); `@Model` novo que a tela lê entra no `StoreSubject` do assunto, com o teste que grava cada tipo | `data/<assunto>/` |
| Campo novo no banco | congela a versão atual (cópia dos modelos dentro dela), cria a seguinte + estágio no `MigrationPlan`, aponta `CurrentSchema` para ela e testa a migração em disco (`Tests/Data/Store/MigrationTests.swift`); nunca editar uma versão publicada. Um estágio `.custom` que transforma dados exige antes a abertura do banco fora do `init` do `App`, medida num aparelho lento com um banco grande (decisão 31) | migração do Room |
| Dados novos numa tela | campo novo no modelo de negócio (e no `@Model`, com nova versão do schema), lido pela ViewModel; `…Row` só se a tela precisar de outro formato | campo no modelo de negócio e na `@Entity` (com migração do Room), convertido no repositório |
| Assunto online (dado do servidor, em memória) | `Data/<Assunto>/<Assunto>Repository.swift` sobre `KeyedResource`/`PagedResource`, `SessionCache`, `sessionCaches.keep(...)` no container; `mapError: ServerFailure.map` (ver "Os três jeitos") | `data/<x>/`, `SnapshotCache`, `@IntoSet` |
| Assunto meio a meio (servidor + banco) | `@Model` no schema; `Data/<Assunto>/Store+<Assunto>.swift` (leituras e o `apply` num save), `<Assunto>Sync.swift` (`SyncSubject`) e `<Assunto>Repository.swift` (banco + `SyncStatus` para a tela); o `SyncEngine` no container; gravação local com `queue(_:)` no mesmo save e `pushPending()` | `data/<x>/` + módulo `sync`, Worker do app |
| Endereço da API, resposta de exemplo | `Data/Network/BrasilAPI.swift` (e o `SampleNetwork` em `#if DEBUG`) | `data/network/` |
| Segundo plano | `BackgroundSync.register` no `startSync` (`+Server`) + as duas chaves no `project.yml` | `SyncWork` + Worker do app |
| Serviço do sistema ou de terceiros | `Services/<Assunto>/`, com protocolo só se houver troca real (dublê em teste, SDK), ligado no `DependencyContainer` | `core/<assunto>/`, ligado em `di/` |
| Dependência nova de uma tela | o `resolve` (ou o `screen` da rota da feature) passa ao `init` da ViewModel o que o container já tem; raiz nova entra no `init` do container e nas duas fábricas | `@Inject` no construtor da ViewModel |
| Flag de launch de debug | `LaunchOptions`, lida só em `DependencyContainer+Launch.swift`, e anotada no `CLAUDE.md` do projeto; app com onboarding ou bloqueio acrescenta `--skip-onboarding` e `--skip-lock` | extra da intent em `di/LaunchOptions.kt`, ignorado fora do debug, e anotado no `CLAUDE.md` |
| Evento de analytics | um caso na lista fechada `AppEvent` (nunca dado que identifique alguém) | um caso em `core/analytics/AppEvent.kt` |
| Tela no analytics | nada: chega pelo `routeName` da rota | o nome da chave em `app/ScreenNames.kt` (a casca relata pelo `ReportVisibleRoute`; o `ScreenNamesTest` confere que toda chave tem nome) |
| Outro serviço de analytics (Mixpanel…) | um motor a mais em `Analytics.start(engines:)` no `+Live`; se o CoreKit não tem o motor, ele entra no CoreKit | `CompositeAnalyticsSink` |
| Teste de ViewModel | o mesmo caminho da tela, em `Tests/Features/` (`<Tela>ViewModelTests.swift`); ajuda de um teste só fica `private` nele, e `Mocks/` guarda só dublês | `test/.../feature/<x>/<tela>/<Tela>ViewModelTest.kt`, com o `MainDispatcherRule` do `corekit-testing` |
| Dublê de teste | `Tests/Mocks/` | `test/.../support/`: `Fake…` (responde o que o teste manda) ou `Memory…` (guarda estado, como os DAOs em memória); nunca biblioteca de mock |
| Dependência, plugin ou ferramenta de build | o `project.yml` (pacote SPM) | a versão no `gradle/libs.versions.toml`; a configuração num convention plugin de `build-logic/` (nunca no `build.gradle.kts` do módulo) |
| Padrão não visual que outro app repete | CoreKit (tag nova), nunca cópia aqui. No CoreKit, API pública e pontos de extensão se avaliam pelo que um app qualquer precisaria, não pelo que os apps de hoje usam; nada fixo que o app deveria escolher; funcionalidade grande entra quando o primeiro app precisa, sem o desenho impedi-la (`CLAUDE.md` dos dois CoreKits) | CoreKit-Android |
| Padrão visual que outro app repete | DSKit (tag nova) | DSKit-Android |

## Testes: cada regra testada uma vez, onde ela mora

| Suíte | Onde | O que cobre |
|---|---|---|
| Domínio | `App/Tests/Domain/<Assunto>/` | as regras e o comportamento dos modelos de negócio |
| Dados | `App/Tests/Data/Store/`, `Tests/Data/<Assunto>/` | gravar, desfazer e registrar na falha, o fluxo que leva cada gravação, as escritas e a conversão de cada assunto (ida e volta `Item` ↔ `ItemRecord`), a migração em disco, a fila em disco, o que cada repositório e `SyncSubject` fazem de seu (caminho, conversão, `apply` num save, 24 h, cancelamento que não é falha); as regras do cache, do motor e da sessão são do CoreKit e não se repetem aqui |
| ViewModels | `App/Tests/Features/` (o caminho da tela) | o que é da tela: estado derivado, textos, validação, qual ação chama o quê, trava, falha que mantém a tela e avisa, a ViewModel solta ao sair |
| Navegação | `App/Tests/Navigation/DestinationTests.swift` | as URLs que viram rota (e as que não), `tab` e `presentation` |
| Composição | `App/Tests/App/` | as telas chegam ao analytics pelo nome da rota (`ScreenReportingTests`); a abertura do banco: as transições, uma vez por processo, a espera do container e o link guardado (`AppLauncherTests`) |
| Visual comum | `App/Tests/DesignSystem/SymbolTests.swift` | cada SF Symbol existe |
| Arquitetura | `Tools/ArchitectureRules/` (`swift test`) | as regras abaixo; o hook do fim da tarefa as roda |
| Fluxos | `App/UITests/` (`-scheme ReferenceAppUITests`) | o caminho principal, com `--uitests` |

**Android** (`app/src/test/`, JUnit 4 com Robolectric; `./gradlew :app:testDebugUnitTest`):

| Suíte | Onde | O que cobre |
|---|---|---|
| Domínio, dados, ViewModels | `domain/`, `data/`, `feature/` (o caminho do código) | o mesmo que no iOS. O Room roda em memória pelo Robolectric (`TestDatabase`) ou atrás de um DAO em memória (`MemoryItemDao`) |
| Composição | `app/` | os nomes das telas no analytics (`ScreenNamesTest`), o caminho de um link até a aba (`DeepLinksTest`), a tela em pt-BR num aparelho em inglês (`core/locale/AppLocaleTest`) |
| Capturas | `feature/<x>/<Tela>ScreenshotTest.kt` | cada estado de exemplo de cada tela em claro, escuro e fonte a 200 % (`app/screenshots/`), com o Accessibility Test Framework falhando em erro (alvo de toque, contraste, rótulo); toda captura estende o `AppScreenshotTest` (`designsystem/`), que mantém os textos em pt-BR como na tela |
| Arquitetura | `architecture/` (`./gradlew :architecture:test`, sem compilar o app) | `ArchitectureTest` (o código), `BuildFilesTest` (os `*.gradle.kts` e o perfil) e `NewRulesTest` (Konsist e as regras de texto), as regras abaixo |
| Desempenho | `benchmarks/` (num aparelho, sob demanda) | os geradores do perfil e as medições; nunca na suíte de unidade |

- **Dublês à mão, sem mock.** `support/` tem `Fake…` (a `FakeBrasilApi`, que responde o que o teste manda e cancela
  como a rede) e `Memory…` (os DAOs e os ajustes em memória); o `Gate` segura um pedido no ar para o teste de dois
  toques. O teste usa a classe real (repositório, ViewModel) com os dublês na fronteira (rede, banco, aparelho), e
  não uma interface por repositório (decisão 40). `MainDispatcherRule` e `RecordingAnalyticsSink` vêm do
  `corekit-testing`. Nada de `Thread.sleep`: espera-se pela condição ou move-se o relógio virtual.
- **Capturas** (decisão 38). O ajudante é o `screenshot-testing` do DSKit-Android (`testImplementation`, posto pelo
  plugin `referenceapp.roborazzi`): a classe estende `DSScreenshotTest` e cada estado é um
  `captureDSScreen("<Tela>_<estado>", theme = { AppTheme(it) }) { … }`. Robolectric com renderização nativa numa tela
  de telefone (360 × 800 dp), o `AppTheme` em volta, o relógio do Compose parado (indicador que gira e cursor que pisca não
  mudam a imagem) e meia escala nos PNG. Toda `XScreen` de `feature/` tem a sua `XScreenScreenshotTest` no espelho
  (ou está em `PENDING_SCREENSHOTS`, que só diminui). Gravar e conferir **no Mac**:
  `./gradlew :app:recordRoborazziDebug` e `./gradlew :app:verifyRoborazziDebug` (o Linux desenha a fonte diferente).
  O `testDebugUnitTest` comum não compara pixel, mas roda o ATF. Mudou uma tela de propósito: grave de novo, olhe as
  imagens no diff e commite junto.

O teste da ViewModel não repete a regra do store nem a do pacote: para tirar um teste repetido, aponte o que cobre a
regra e prove com uma mutação. Esperas pelo fluxo com `eventually`, ou `waitUntil` (que falha no lugar quando não chega)
e `holdsThroughout` (para "isso não acontece"), os três do CoreKitTesting; nunca
`Task.sleep`, `Thread.sleep` nem uma contagem de `Task.yield()`, que passam no Mac rápido e falham no CI. O mock do banco
(`Tests/Mocks/ReferenceAppStoreMock.swift`) é o store real em memória com `failsSave`; o analytics nos testes é o
`RecordingAnalyticsClient` do CoreKitTesting (eventos, erros, telas, a chave). Testes espelham as pastas de código, com o nome da tela ou da parte, nunca o
da rodada.

**Mutação (dono, 27/11; decisão 47).** Um teste que passa não prova que ele pega um erro: a mutação
troca uma linha do código (`<` por `<=`, `true` por `false`, uma chamada tirada) e confere se algum teste falha. No fim
da feature, `Scripts/mutation.sh` (iOS) e `scripts/mutation.sh` (Android) rodam só nos arquivos mudados do escopo (domínio, ViewModels e, em
Data, repositórios, DTOs e o que tem regra), numa cópia do repositório, nunca no de trabalho. Meta: 80 % por arquivo
(mortos ÷ mortos + sobreviventes + sem cobertura) e nenhum sobrevivente novo num arquivo que já estava em 100 %
(`mutation-perfect.txt`). Cada sobrevivente sai com arquivo, linha, a mutação e o teste espelho que devia pegá-lo, e se
resolve com teste novo ou asserção mais forte, nunca mudando o código de produção. Um mutante equivalente (a troca não
muda nada que um teste veja) só entra em `mutation-equivalents.tsv`, com o motivo, com o ok do dono; o Claude Code
pergunta antes de editar essa lista. Ferramentas: o swift-mutation-testing (compilado de uma tag, cerca de 3 min por
mutante: cada um abre o app no simulador; o script para acima de 30 min estimados até o ok do dono) e o PIT pelo
convention plugin `<app>.mutation`, um arquivo por vez só com o teste espelho (segundos). Função de uma linha não vira
mutante no iOS: lá a garantia continua sendo o teste espelho. Uma morte em que o código mutado nem rodou (o simulador não
falou com o teste) é "sem veredito", nunca nota. O fluxo inteiro, dos casos aprovados à mutação, é a skill
`testes-primeiro` de cada repositório. Nos dois, o CI também a roda, pelo botão (`heavy.yml`).

## Teste de arquitetura

`Tools/ArchitectureRules/Tests/ArchitectureRulesTests/ArchitectureTests.swift` usa o `ArchitectureCheck` do
`CoreKitArchitecture` (CoreKit 0.1.26+, só `Foundation`, iOS e macOS) num pacote de macOS: `swift test --package-path
Tools/ArchitectureRules` lê os fontes sem compilar o app, em segundos, e é o que o hook do fim da tarefa roda
(decisão 44). Ele roda sobre o código de produção
(os ramos `#if DEBUG`, onde vivem os previews e o container de preview, ficam de fora, com as linhas mantidas) e falha
com arquivo e linha quando:

- um `@Model` (os nomes vêm do código) é citado fora de `Data/`;
- um arquivo de `Domain/` importa algo além de `Foundation`/`CryptoKit` ou cita store, `ModelContext`, container,
  analytics, `UserDefaults`, `NotificationCenter`, `Date()` ou `Date.now`;
- uma tela lê `.revision`; aparece `@Query`; uma View ou ViewModel importa SwiftData ou lê `\.modelContext`;
- uma View ou ViewModel lê `Date()`, `Date.now`, `UserDefaults.standard` ou `NotificationCenter.default`;
- uma ViewModel é montada (`XViewModel(`) fora de `Navigation/`; uma View monta store ou serviço;
- uma View carrega com `onFirstAppear`, ou chama `viewModel.load(` fora de um `.task { … }` de uma linha (a regra lê
  linha a linha);
- um componente (`DesignSystem/Components/`) lê do ambiente o coordinator, o navigator ou uma dependência;
- o `DependencyContainer` aparece fora de `App/` e `Navigation/`;
- alguém fora de `DependencyContainer+Launch.swift` lê os argumentos do processo;
- aparece uma tela (`struct …: View`) em `App/` além da `RootView`;
- `Data/` importa SwiftUI, DSKit ou UIKit;
- aparece `systemImage: "…"` ou `systemName: "…"` literal fora de `DesignSystem/Symbol.swift`;
- uma notificação é postada ou observada fora de `Services/`;
- entra Combine, `ObservableObject`/`@Published` ou `catch { }` vazio;
- `import CoreKitNetwork` aparece fora de `Data/` e `App/`;
- uma View ou ViewModel cita `SyncEngine`, `KeyedResource`, `PagedResource`, `SessionCaches`, `Outbox`,
  `BackgroundSync`, `NetworkServing` ou `NetworkService` (ela recebe valores, `Loadable` e `SyncStatus`, e pede ao
  repositório);
- aparece pasta `Views/`, `ViewModels/`, `Core/`, `Utils/`, `Helpers/` ou `Extensions/`;
- um arquivo de `Domain/` cita um tipo que o app declara fora do `Domain/` (uma rota, um tipo de tela, um serviço,
  um repositório), contando comentário, texto e `#if DEBUG` como fora (`DomainKnowsNoOneTests`);
- uma classe de `Data/` com `clear()` não é `SessionCache`, ou o container a monta fora de `sessionCaches.keep(...)`
  (`SessionCacheRegistrationTests`, que lê `Data/` e o container);
- um caminho citado entre crases no `CLAUDE.md`, no `ARQUITETURA.md`, no `README.md`, nas rules ou nas skills não
  existe (`DocumentedPathsTests`; só os caminhos das pastas do iOS, porque este arquivo também cita as do Android, e
  nome a nome, porque o disco do Mac não diferencia `Sources/` de `sources/`);
- um texto que uma tela desenha (`Text`, `Button`, `Label`, `TextField`, `navigationTitle`, `title:`/`message:` de um
  componente) não está no `Localizable.xcstrings` (`CatalogTextsTests`; fora `#if DEBUG`, comentário e texto com
  interpolação), porque o `xcodebuild` não grava o catálogo;
- um ternário de dois literais é atribuído a uma propriedade, ou um literal entra numa tupla (o texto não chega ao
  catalog; ver "Textos e localização"). Essa regra atravessa linhas e lê o arquivo inteiro, fora do
  `ArchitectureCheck`;
- um plural sai com o número escrito à mão, um texto de produto é colado, ou `Text` escolhe entre dois textos num
  ternário (Textos 4, 5 e 7);
- uma View ou um arquivo de `DesignSystem/` guarda um aviso num estado seu; `DesignSystem/` importa ou chama um
  serviço do sistema; uma View monta player ou gravador do app;
- alguém manda a identidade do usuário ao crash reporter ou à telemetria (`setUserID`, `SentrySDK.setUser`,
  `enduser.`); um `…Fixtures`/`…Mock` de `Sources/` aponta para `https://`;
- um `retry…()`/`refresh…()` assíncrono de ViewModel roda fora de um `SingleFlight` (lê a função inteira), ou um teste
  dorme ou conta `Task.yield()`, ou uma ViewModel pede `load…()` dentro do `for await` do fluxo
  (`ScreenFlightAndWaitTests`);
- um `Symbol` vai a `Image(_:)` ou a `image:` como nome de asset.

No mesmo pacote, as regras de estrutura pelo Harmonize (`StructureRules.swift`, que lê a sintaxe, numa suíte em série:
o cache de arquivos do Harmonize trava em paralelo) e as dos dublês e dos arquivos (`TextAndDoubleRules.swift`):

- toda tela (`struct <Tela>View: View` em `<Tela>View.swift`) tem a `<Tela>ViewModel` na mesma pasta;
- toda ViewModel é `@MainActor @Observable final class`, não guarda `Navigator` nem `Coordinator` e tem o seu
  `<X>ViewModelTests` no espelho de `Tests/`;
- uma feature não usa tipo de outra (o que duas dividem sobe para `Domain/`, `DesignSystem/`, `Services/` ou
  `Navigation/`);
- `Domain/` só declara `struct`/`enum`; enum de rotas só em `Navigation/`; `protocol XRepository` só com o
  `XRepositoryMock` em `Tests/Mocks/`;
- ponte com o UIKit só na lista `allowedUIKitBridges` (vazia no esqueleto), cada uma com o motivo;
- dublê fora do main actor guarda o estado atrás de um lock; dublê do app abre com `#if DEBUG`; nenhum arquivo
  `+Previews`/`Pieces`; todo `swiftlint:disable` tem o motivo ao lado ou logo acima;
- `theRulesSeeTheSources` confere que as regras enxergam as telas (um escopo vazio passaria em tudo).

Cada regra com baseline falha quando uma entrada deixa de acontecer, então a lista só diminui. As regras de texto que
cabem numa linha (tokens do DSKit, API obsoleta, concorrência, `RetryPolicy.none`, `ISO8601DateFormatter`) são do
SwiftLint (`.swiftlint.yml` na raiz, com a baseline `.swiftlint.baseline.json`), e o hook antes de gravar as roda sobre
o conteúdo proposto.

**Android** (`architecture/`, módulo JVM desde a decisão 44): o `ArchitectureTest`, sobre o `ArchitectureCheck` do
`corekit-testing`, tem as mesmas regras com os nomes do Android (`@Entity` no lugar de `@Model`, `Navigator`,
`hiltViewModel`, `BuildConfig` só em `di/`, as flags lidas só em `di/`, `SharedPreferences` só em `core/` e `di/`,
texto literal numa tela no lugar do catalog, também o que um componente do DSKit recebe por posição) e as da proposta
Now in Android:

- um `stateIn(` em `feature/` (use `stateInScreen`), ou `SharingStarted.Eagerly`/`Lazily` em qualquer lugar;
- uma ViewModel expõe `MutableStateFlow`/`MutableSharedFlow` sem `private`;
- uma `NavKey` é declarada fora de `feature/*/navigation/` e de `app/`; uma tela ou componente recebe o `Navigator`;
- um teste importa `io.mockk`, `org.mockito` ou `mockito-kotlin`, ou dorme (`Thread.sleep`);
- **uma `fun XScreen(` de `feature/` não tem `XScreenScreenshotTest` no espelho de testes**, nem está em
  `PENDING_SCREENSHOTS` (a lista só diminui: o `thePendingScreenshotsAreStillPending` falha se uma tela da lista
  ganhou captura);
- e as que atravessam arquivos: tela sem ViewModel, ViewModel que nenhuma rota recebe, `retry…()`/`refresh…()` fora
  de um `SingleFlight`, carga dentro do fluxo, cache de sessão fora do conjunto do `SessionCaches`.

O `NewRulesTest` soma a fronteira entre features e o domínio pelo Konsist (um tipo de `feature/<a>/` usado em
`feature/<b>/`, chaves de navegação incluídas; `domain/` só com `data class`, `enum`, `sealed`, `value class` ou
`object`), toda ViewModel com o seu teste no espelho, o `catch` largo numa função `suspend` depois do
`CancellationException`, e as regras de texto de `architecture/src/test/resources/text-rules.tsv` (nada de `!!` em
produção; `Color(0x…)`, `N.sp` e `padding(N.dp)` só em `designsystem/`; nada de `Icons.Filled…`), que o hook antes de
gravar também lê.

O `BuildFilesTest` lê os `*.gradle.kts` (fora os submódulos) e falha quando:

- um módulo declara `compileSdk`, `minSdk`, `targetSdk`, `jvmToolchain`, `compileOptions`, `kotlinOptions` ou
  `apply(from = …)` (é do convention plugin), ou existe `buildSrc/`;
- uma coordenada tem versão literal (`"grupo:artefato:1.2"`) ou um plugin tem `version "x"` (é do catálogo);
- **a versão de loja não tem perfil:** `app/src/release/generated/baselineProfiles/baseline-prof.txt` não existe ou
  não tem regra do pacote do app, o `:benchmarks` não tem o gerador da abertura (`includeInStartupProfile = true`), ou
  uma aba do `TopLevelDestination` não tem o seu `<Aba>BaselineProfile`.

O `DocumentedPathsTest` é o `DocumentedPathsTests` do iOS: um caminho citado entre crases no `CLAUDE.md`, no
`ARQUITETURA.md`, no `README.md`, nas rules ou nas skills tem de existir. Só confere os caminhos das pastas do Android
(`app/`, `build-logic/`, `gradle/`, `scripts/`, `.claude/`, `.github/`, `feature/`, `data/`, minúsculas), nome a nome,
porque o disco do Mac não diferencia `Data/` de `data/`; aceita o caminho relativo ao pacote do app, e o tipo sem o `.kt`.

Testes ao lado conferem que as regras enxergam as telas, plantam uma violação por regra (cada uma tem de voltar com o
nome dela) e conferem que as formas permitidas passam. **Regra nova entra no teste junto com o texto daqui e com a sua
violação plantada**; para provar no código de verdade, plante a violação num arquivo, rode só `ArchitectureTests` e
desfaça (ver `testes.md`, nas rules).
