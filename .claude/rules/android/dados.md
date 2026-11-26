---
paths:
  - "Android/app/src/main/kotlin/**/data/**"
  - "Android/app/src/test/kotlin/**/data/**"
  - "Android/app/src/test/kotlin/**/support/**"
---
# Dados (Android)

- O jeito do assunto como no iOS (`ARQUITETURA.md`, "Os três jeitos"): offline (Room: `@Entity`, DAO e repositório em
  `data/<assunto>/`), online (`SnapshotCache` sobre os blocos do CoreKit-Android, com `@IntoSet`), meio a meio (o módulo
  `sync` do CoreKit-Android com um Worker do app).
- O DAO entrega o fluxo, o repositório converte para o modelo de negócio (com `distinctUntilChanged`); a `@Entity` não
  sai de `data/`. Sem sinal manual de "mudou".
- Interface só onde há troca real; o resto é `class X @Inject constructor(...)`. Cache de sessão entra no conjunto do
  `SessionCaches` (garantido: AT).
- Dublês à mão em `support/` (`Fake…`, `Memory…`), nunca biblioteca de mock (garantido: AT); o `Gate` segura um pedido
  no ar para o teste de dois toques.
- Migração do Room por versão (`app/schemas/`).

Fonte: `ARQUITETURA.md`, "Dados", "Os três jeitos" e "Testes".
