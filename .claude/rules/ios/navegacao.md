---
paths:
  - "iOS/App/Sources/Navigation/**"
  - "iOS/App/Tests/Navigation/**"
---
# Navegação (iOS)

- `Navigation/Destination.swift` tem todas as rotas num enum, com `tab`, `opensOnSelectedTab`, `presentation`,
  `replacesStack`, `init?(url:)` e `routeName` (sem dado), e monta cada tela no `resolve`. Enum de rotas só em
  `Navigation/` (garantido: Harmonize "destinations live in Navigation/"). Passou de umas 30 rotas: um enum por
  feature em `Navigation/<Feature>Navigation.swift`, com `screen(_:)`.
- É o único lugar que monta ViewModel (garantido: AT); a tela sem rota tem a sua função ao lado (`storeRecovery()`).
- A `MainTabView` é a casca: navegação, sem ViewModel nem regra; o contador da aba é da `TabBadgesViewModel`, e a casca
  nunca lê o store nem um fluxo (garantido: AT).
- O `Navigator` mora no ponto mais alto que vive o app inteiro: sem login, `@State` da `MainTabView`; com login, da
  `RootView`, nunca da `MainTabView`.
- Deep link: `.onOpenURL { navigator.open($0) }`; caso novo no `init?(url:)` + teste em `Tests/Navigation/DestinationTests.swift`.

Fonte: `ARQUITETURA.md`, "Navegação".
