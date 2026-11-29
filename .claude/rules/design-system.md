---
paths:
  - "App/Sources/DesignSystem/**"
  - "App/Sources/Features/**/*View.swift"
  - "App/Resources/Assets.xcassets/**"
---
# Design system e visual (iOS)

- Fora de `DesignSystem/`, layout só por token do DSKit: `DSSpacing`, `DSRadius`, `dsShadow`, `DSMotion`,
  `DSTypography`, cor por token ou colorset; nunca número, `.white`/`.black`/`Color(red:)` nem `ProgressView` de
  carregamento, vazio ou com legenda (é o `DSLoadingState`) (garantido: lint `ds_*`). Sem API obsoleta do SwiftUI (garantido: lint).
- Ícone só pelo `Symbol` (nome pelo significado, em `DesignSystem/Symbol.swift` e em `Symbol.all`): nunca
  `systemImage:`/`systemName:` literal (garantido: AT + lint) nem `Image(Symbol.x)` como asset (garantido: AT).
- `Components/` recebe dados e closures: não lê coordinator, navigator nem dependência do ambiente e não cita `@Model`
  (garantido: AT). `DesignSystem/` só desenha: Fototeca, contatos, localização e notificações são `Services/`.
- Extensão ou modificador só se esconde uma decisão que pode mudar, junta passos repetidos em duas telas ou dá nome ao
  que não é óbvio; o que não se justifica no app não vai para o DSKit (decisão 42).
- Ponte com o UIKit (`UIViewRepresentable`) só na lista do Harmonize (`allowedUIKitBridges`, vazia no esqueleto), com
  o motivo de cada (garantido: Harmonize). Exceção ao lint leva `swiftlint:disable` com o motivo ao lado ou logo acima
  (garantido: Harmonize).
- A cor do app é o asset `Accent` (não `AccentColor`).

Fonte: `ARQUITETURA.md`, "Ícones", "Telas e ViewModels" (Componente) e "Onde mora cada tipo de regra".
