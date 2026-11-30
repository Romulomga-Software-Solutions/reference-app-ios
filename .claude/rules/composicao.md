---
paths:
  - "App/Sources/App/**"
  - "App/Tests/App/**"
---
# Composição (iOS)

- `App/` tem só a raiz (`<App>App`, `RootView`, `DependencyContainer/`); nenhuma tela além da `RootView` (garantido: AT).
- O container só aparece em `App/` e `Navigation/` (garantido: AT); sem singleton nem service locator.
- `+Launch` é o único que lê `ProcessInfo` (garantido: AT). Flag nova entra no `LaunchOptions` e no `CLAUDE.md`. A
  exceção é o `--analytics-debug`, lido pelo CoreKit: a regra vale para o código do app, não para o processo.
- **Abertura do banco:** quem abre é o `AppLauncher`, uma vez por processo e fora da thread principal (o SwiftData trava
  com dois containers para os mesmos modelos). Fica síncrono no `start` o que precisa acontecer antes de o app
  terminar de abrir: o analytics (um crash na migração tem de chegar ao Crashlytics) e o `BackgroundSync.register` (o
  sistema recusa um registro tardio); a rodada do segundo plano espera o container. Um deep link que chega durante a
  abertura espera as abas (`hold`/`takeHeldURL`).
- **Segundo plano:** o id `com.romulomga.referenceapp.sync` está no `BGTaskSchedulerPermittedIdentifiers` do
  `project.yml`. Registrar um id que não está lá derruba o app; o `BackgroundSync` do CoreKit confere e, sem as chaves,
  só avisa no log. Trocou o id, troque nos dois lugares.
- `+Live` é o único que liga SDK e recurso real (`Analytics.setCollectionEnabled`, `Analytics.start`, `reportScreens`);
  `+Preview` é a mesma classe com banco em memória e `NoopAnalyticsClient()`, em `#if DEBUG`; `+Server` liga o sync.
- `.dsTheme(.default)` na raiz: é de onde vem o `.tint` (o asset `Accent`, não `AccentColor`).

Fonte: `ARQUITETURA.md`, "Composição", "DI" e "Analytics".
