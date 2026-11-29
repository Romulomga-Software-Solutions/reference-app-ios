---
paths:
  - "App/Sources/Features/**/*View.swift"
  - "App/Sources/Navigation/**"
  - "App/Sources/App/RootView.swift"
---
# Telas (iOS)

Modelo a copiar: `Features/Holidays/HolidaysView.swift` (leitura online) e `Features/Items/ItemEditor/` (formulário).

- Uma tela = `<Tela>View.swift` com a `struct <Tela>View: View` e as subviews `private` no mesmo arquivo, mesmo grande;
  sem arquivos `+Previews`/`Pieces` (garantido: Harmonize "one screen, one file").
- Toda tela tem `<Tela>ViewModel` na mesma pasta, montada em `Navigation/` pelo `Destination.resolve` (garantido:
  Harmonize "every screen has a view model" + AT `XViewModel(` fora de `Navigation/`). A View a guarda em `@State`, com
  `init(viewModel:)` e `State(wrappedValue:)`, sem `@autoclosure`.
- A View só desenha: layout, foco, teclado, diálogos, Dynamic Type, acessibilidade e texto fixo. Não monta store,
  serviço, player nem gravador, não lê `Date()`, `UserDefaults.standard` nem `NotificationCenter`, não importa SwiftData
  nem lê `\.modelContext`, não cita `SyncEngine`, blocos de cache nem `NetworkService` (garantido: AT).
- Carregar é `.task { await viewModel.observe() }`; formulário, `.task { viewModel.load() }` numa linha; nunca
  `onFirstAppear` (garantido: AT). O estado "ainda não li" desenha nada, nunca vazio nem spinner.
- O aviso é da ViewModel: a View só liga `.dsToast(Bindable(viewModel).notice)` e nunca o copia para um `@State` seu
  (garantido: AT). A tela navega pelo `Coordinator` da sua pilha, no ambiente; a ViewModel devolve a rota.
- O título da barra fica no nível de fora da tela (`.navigationTitle` no `body`, não dentro de um `if`), senão o título
  grande nasce pequeno.
- Layout só por token do DSKit; ver `.claude/rules/design-system.md`.

Fonte: `ARQUITETURA.md`, "Telas e ViewModels", "Dados" (A tela) e "Teste de arquitetura".
