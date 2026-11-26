---
paths:
  - "iOS/App/Sources/Data/**"
  - "iOS/App/Tests/Data/**"
  - "iOS/App/Tests/Mocks/**"
---
# Dados: o store e os repositórios (iOS)

Escolha o jeito de cada assunto antes de escrever (`ARQUITETURA.md`, "Os três jeitos de um assunto"): offline
(`Data/Items/`), online (`Data/Holidays/`), meio a meio (`Data/Banks/` + `Data/Sync/`). Na dúvida, offline.

- O store é a fonte da verdade e entrega modelos de negócio; a tela não usa `@Query`, não vê `@Model` nem DTO
  (garantido: AT). O `@Model` (`<Nome>Record`) mora só em `Data/`, com a conversão em `Data/<Assunto>/Store+<Assunto>.swift`.
- `Data/` tem só pastas na raiz e não importa SwiftUI, DSKit nem UIKit (garantido: AT). `import CoreKitNetwork` só em
  `Data/` e `App/` (garantido: AT).
- Tipo novo lido por uma tela entra no `StoreSubject` do assunto, com o teste que grava cada tipo (decisão 29).
- Toda escrita passa pelo store e termina em `save()`, que devolve `Bool`; falha faz `rollback`, registra no analytics
  e devolve `false`. Quem avisa é a ViewModel.
- **Banco versionado:** mudança num `@Model` publicado congela a versão atual, cria a seguinte + estágio no
  `MigrationPlan`, aponta `CurrentSchema` e testa a migração em disco. Nunca edite uma versão publicada. Nunca renomeie
  a classe `@Model` sem migração.
- Online: `KeyedResource`/`PagedResource` com `mapError: ServerFailure.map` (devolve `nil` para cancelamento), um
  `SessionCache` montado em `sessionCaches.keep(...)` (garantido: `SessionCacheRegistrationTests`). Gravação online:
  servidor primeiro, depois o cache; timeout ou cancelada no ar faz `invalidate()`.
- Meio a meio: `SyncSubject` + fila (`queue(_:)` no mesmo save) + `pushPending()`; o `apply` grava dados e estado num
  save só.
- Protocolo só onde há troca real (o store é a classe concreta; o mock é subclasse em memória); `protocol XRepository`
  só com `XRepositoryMock` em `Tests/Mocks/` (garantido: Harmonize). Método que o mock sobrescreve fica na classe.
- Dublê fora do main actor guarda o estado atrás de um lock (`OSAllocatedUnfairLock`) (garantido: Harmonize). Dado de
  mentira do Release nunca aponta para a rede (garantido: AT). Nada sai para a internet fora do app de verdade.
- `ISO8601DateFormatter` vira `Date.ISO8601FormatStyle`; `RetryPolicy.none` por extenso (garantido: lint).

Fonte: `ARQUITETURA.md`, "Dados", "Os três jeitos de um assunto" e "A rede"; `CLAUDE.md`, "Armadilhas".
