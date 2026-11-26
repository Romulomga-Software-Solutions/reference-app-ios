---
paths:
  - "Android/app/src/main/res/values/**"
  - "Android/app/src/main/kotlin/**/feature/**"
---
# Textos (Android)

- `res/values/strings.xml`, só pt-BR; a tela fixa a língua com `useAppLocale()` (garantido: AT); nada de copiar os
  textos de uma biblioteca.
- Texto fixo por `stringResource`; texto decidido como `StringRes` na ViewModel; plural por `plurals`; nunca texto
  colado com `+` ao lado de um texto localizado.

Fonte: `ARQUITETURA.md`, "Textos e localização".
