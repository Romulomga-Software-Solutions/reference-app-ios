---
paths:
  - "Android/app/src/main/kotlin/**/di/**"
  - "Android/app/src/main/kotlin/**/app/**"
---
# Composição e navegação (Android)

- Hilt pelo convention plugin; os `@Module` só em `di/` (garantido: AT): `AppModule` (o único que lê o `BuildConfig`),
  `DataModule` e `LaunchOptions` (as flags de debug, lidas da intent só ali).
- Navigation 3 com o `Navigator` do CoreKit-Android: `feature/<x>/navigation/<X>Navigation.kt` com a `sealed interface
  XKey : NavKey` (`@Serializable`, só ids) e as entradas; a chave nunca é declarada fora de `navigation/` e de `app/`
  (garantido: AT). `app/TopLevelDestination` (as abas), `app/MainTabs` (a casca), `app/AppRoot`.
- Deep link pela `DeepLinkInbox` do CoreKit-Android (`AppModule.links()`), aberto uma vez com `ReceiveDeepLinks`; onde
  cai é da chave (`NavigableKey`). Caso novo com teste em `app/DeepLinksTest.kt`.
- Tela no analytics: o nome da chave em `app/ScreenNames.kt` (o `ScreenNamesTest` confere).

Fonte: `ARQUITETURA.md`, "DI", "Navegação" e "Analytics".
