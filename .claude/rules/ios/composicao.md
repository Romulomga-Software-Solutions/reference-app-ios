---
paths:
  - "iOS/App/Sources/App/**"
  - "iOS/App/Tests/App/**"
---
# Composição (iOS)

- `App/` tem só a raiz (`<App>App`, `RootView`, `DependencyContainer/`); nenhuma tela além da `RootView` (garantido: AT).
- O container só aparece em `App/` e `Navigation/` (garantido: AT); sem singleton nem service locator.
- `+Launch` é o único que lê `ProcessInfo` (garantido: AT); o `AppLauncher` abre o banco fora da thread principal, uma
  vez por processo; o analytics e o `BackgroundSync.register` ficam síncronos no `start`. Flag nova entra no
  `LaunchOptions` e no `CLAUDE.md`.
- `+Live` é o único que liga SDK e recurso real (`Analytics.setCollectionEnabled`, `Analytics.start`, `reportScreens`);
  `+Preview` é a mesma classe com banco em memória e `NoopAnalyticsClient()`, em `#if DEBUG`; `+Server` liga o sync.
- `.dsTheme(.default)` na raiz.

Fonte: `ARQUITETURA.md`, "Composição", "DI" e "Analytics".
