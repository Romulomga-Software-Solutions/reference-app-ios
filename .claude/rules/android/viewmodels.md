---
paths:
  - "Android/app/src/main/kotlin/**/feature/**/*ViewModel.kt"
---
# ViewModels (Android)

Modelo a copiar: `feature/holidays/HolidaysViewModel.kt` (+ `HolidaysViewModelTest`).

- `@HiltViewModel`; estado `StateFlow<XUiState>` montado por `stateInScreen` a partir dos fluxos do repositório; o que é
  exclusivo numa `sealed interface XContent` dentro do `data class XUiState`. Nenhum `MutableStateFlow` público, nenhum
  `stateIn` direto, nada de `SharingStarted.Eagerly`/`Lazily` (garantido: AT).
- Recebe pelo construtor o que usa; argumento da chave por `@AssistedInject` com a fábrica.
- A carga se pede uma vez, no `onStart`, nunca dentro do laço do fluxo (garantido: AT).
- Toda ação que grava, envia, apaga, abre ou pergunta, e todo `retry…()`/`refresh…()`, roda num `SingleFlight`
  (garantido: AT).
- Uma feature não usa tipo de outra, chaves de navegação incluídas (garantido: Konsist `featuresDoNotReachIntoEachOther`).
- Toda ViewModel tem `<X>ViewModelTest.kt` no espelho de `app/src/test` (garantido: `everyViewModelHasItsTest`).
- Em função `suspend`, um `catch` de `Exception`/`Throwable` vem depois de `catch (e: CancellationException) { throw e }`
  (garantido: `aSuspendCatchNeverSwallowsTheCancellation`).

Fonte: `ARQUITETURA.md`, "Telas e ViewModels", "Os três jeitos" e "Toque duplo".
