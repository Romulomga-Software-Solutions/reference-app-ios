---
paths:
  - "Android/app/src/main/kotlin/**/domain/**"
  - "Android/app/src/test/kotlin/**/domain/**"
---
# Domínio (Android)

- `domain/<assunto>/` no módulo `app`: modelos de negócio e regras em Kotlin puro; só `data class`, `enum`, `sealed`,
  `value class` ou `object` (garantido: Konsist `theDomainDeclaresOnlyValues`). A hora entra por parâmetro.
- Não importa outra camada do app (garantido: AT). Regra de negócio ou repetida em duas telas mora aqui, com JUnit.

Fonte: `ARQUITETURA.md`, "Domínio".
