---
paths:
  - "App/Sources/Features/**/*ViewModel.swift"
---
# ViewModels (iOS)

Modelo a copiar: `Features/Holidays/HolidaysViewModel.swift` (+ `Tests/Features/Holidays/HolidaysViewModelTests.swift`).

- `@MainActor @Observable final class <Tela>ViewModel` (garantido: Harmonize); estado como enum/struct; sem Combine,
  `ObservableObject` nem `@Published` (garantido: AT).
- Dependências só pelo `init`, entregues pelo `Destination.resolve`; o `init` não lê nada (o SwiftUI monta a ViewModel
  de novo a cada redesenho do pai). A hora entra por `now: () -> Date` (`Date.init` no `resolve`).
- O dado vem do store ou do repositório: `observe()` faz a carga idempotente **uma vez, antes do laço**, e depois
  `for await` no fluxo; nunca `load…()` dentro do `for await` (garantido: AT `ScreenFlightAndWaitTests`). A leitura
  passada a `store.values` captura só o store (`{ [store] in store.items() }`), para a ViewModel ir embora quando a tela
  sai. Ela vai entre parênteses: `for await x in store.values(of: .items) { … } {` com closure final não compila.
- Formulário lê uma vez, por valor, e ignora a segunda chamada.
- Toda ação que grava, envia, apaga, abre ou pergunta roda num `SingleFlight` (`KeyedSingleFlight` por linha); o botão
  lê `isRunning`; nada de `isSaving` à mão; todo `retry…()`/`refresh…()` no voo (garantido: AT). O Salvar síncrono que
  fecha a folha usa a trava de mão única `isClosing`.
- Gravação que falha: `notice = .saveFailed` e a tela fica aberta com o digitado. Evento de analytics só depois de
  gravar.
- Texto que depende de decisão é `LocalizedStringResource`; ver `.claude/rules/textos.md`.
- Nunca segura `Navigator` nem `Coordinator` (garantido: Harmonize). Uma feature não usa tipo interno de outra
  (garantido: Harmonize "features do not reach into each other"): o que duas dividem sobe para `Domain/`,
  `DesignSystem/`, `Services/` ou `Navigation/`.
- Toda ViewModel tem `<X>ViewModelTests` no espelho de `Tests/` (garantido: Harmonize).

Fonte: `ARQUITETURA.md`, "Telas e ViewModels", "Os três jeitos" e "Toque duplo".
