---
paths:
  - "iOS/App/Sources/Domain/**"
  - "iOS/App/Tests/Domain/**"
---
# Domínio (iOS)

- `Domain/<Assunto>/` (pasta do app, nunca pacote) tem os modelos de negócio e as regras: `struct` ou `enum` de valor
  (`Identifiable`, `Equatable`, `Sendable`), nunca `class` (garantido: Harmonize "domain declares only values").
- Regra é cálculo: entra valor, sai valor; a hora entra por parâmetro. Regra de negócio, de cálculo ou repetida em duas
  telas mora aqui, com teste em `Tests/Domain/<Assunto>/`.
- Só `Foundation` (e `CryptoKit`); nunca store, `@Model`, `ModelContext`, container, analytics, `UserDefaults`,
  `NotificationCenter`, `Date()`, `Date.now` nem um tipo que o app declara fora de `Domain/` (garantido: AT +
  `DomainKnowsNoOneTests`). O erro que a tela vê é o `Domain/Server/ServerFailure`.

Fonte: `ARQUITETURA.md`, "Domínio" e "Onde mora cada tipo de regra".
