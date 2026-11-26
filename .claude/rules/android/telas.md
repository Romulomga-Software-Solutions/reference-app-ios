---
paths:
  - "Android/app/src/main/kotlin/**/feature/**/*Screen.kt"
  - "Android/app/src/main/kotlin/**/app/**"
---
# Telas (Android)

Modelo a copiar: `feature/holidays/` (`HolidaysScreen.kt`, `HolidaysViewModel.kt`) e o teste de captura dela.

- `feature/<x>/<Tela>Screen.kt` com `XRoute` (recebe a ViewModel, coleta com `collectAsStateWithLifecycle`, liga o aviso
  pelo `NoticeEffect`), `XScreen(state, …, onX = {})` só desenhando, os composables `private` e o `internal object
  XSamples`; subpasta `<tela>/` quando a feature tem duas telas ou mais; nada de `components/` em feature.
- Toda tela com estado tem ViewModel, e toda ViewModel é pega por uma rota (garantido: AT). A tela nunca recebe o
  `Navigator` (garantido: AT); recebe callbacks.
- Nada de `LaunchedOnce` nem carga em `LaunchedEffect` da tela: a carga idempotente vai no `onStart` do fluxo da
  ViewModel e na volta (`TrackAppearance { viewModel.onAppear() }`).
- Toda `Activity` chama `useAppLocale()` no `attachBaseContext` (garantido: AT).
- Toda `fun XScreen(` tem `XScreenScreenshotTest` no espelho (garantido: AT `PENDING_SCREENSHOTS`); ver `android/testes.md`.
- Layout só por token; ver `android/design-system.md`.

Fonte: `ARQUITETURA.md`, "Telas e ViewModels" e "Mapa das pastas (Android)".
