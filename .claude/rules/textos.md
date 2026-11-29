---
paths:
  - "App/Sources/Features/**"
  - "App/Sources/DesignSystem/**"
  - "App/Resources/Localizable.xcstrings"
---
# Textos (iOS)

- String Catalog (`Resources/Localizable.xcstrings`, pt-BR); sem enum de textos à mão.
- Texto fixo: literal na View. Texto que depende de decisão: `LocalizedStringResource` (ou `DSToastMessage`) na
  ViewModel, testado ali. Texto repetido: um lugar em `DesignSystem/` (`Notices.swift`).
- Plural no catálogo ("Vary by Plural"), nunca um ramo no 1 escrito à mão; nunca texto colado com `+` ou pedaço que
  termina em espaço ou dois-pontos; ternário de dois literais numa propriedade e literal em tupla passam por constante
  com tipo; ternário dentro de `Text` leva `LocalizedStringKey("…")` no primeiro ramo (garantido: AT).
- O `xcodebuild` não grava o `.xcstrings`: compile no Xcode (ou `StringCatalogEdit`) e commite o catálogo. Texto
  novo numa tela entra no catálogo na mesma entrega (garantido: AT `CatalogTextsTests`, que lê os literais das telas).

Fonte: `ARQUITETURA.md`, "Textos e localização".
