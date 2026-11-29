---
paths:
  - "App/Sources/Data/**"
  - "App/Tests/Data/**"
  - "App/Tests/Mocks/**"
---
# Dados: o store e os repositórios (iOS)

Escolha o jeito de cada assunto antes de escrever (`ARQUITETURA.md`, "Os três jeitos de um assunto"): offline
(`Data/Items/`), online (`Data/Holidays/`), meio a meio (`Data/Banks/` + `Data/Sync/`). Na dúvida, offline.

- O store é a fonte da verdade e entrega modelos de negócio; a tela não usa `@Query`, não vê `@Model` nem DTO
  (garantido: AT). O `@Model` (`<Nome>Record`) mora só em `Data/`, com a conversão em `Data/<Assunto>/Store+<Assunto>.swift`.
- `Data/` tem só pastas na raiz e não importa SwiftUI, DSKit nem UIKit (garantido: AT). `import CoreKitNetwork` só em
  `Data/` e `App/` (garantido: AT).
- Tipo novo lido por uma tela entra no `StoreSubject` do assunto, senão a tela não vê as gravações dele; o teste do
  assunto no `ReferenceAppStoreTests` grava cada tipo listado e confere (decisão 29).
- Toda escrita passa pelo store e termina em `save()`, que devolve `Bool`; falha faz `rollback`, registra no analytics
  e devolve `false`. Quem avisa é a ViewModel.
- **Banco versionado** (a versão atual é a do `CurrentSchema`; cada versão carrega a própria cópia dos modelos):
  mudança num `@Model` depois de publicado copia os modelos da versão atual para a `SchemaV<n+1>`, acrescenta o
  estágio no `MigrationPlan`, aponta `CurrentSchema` e os `typealias` para ela e ganha no `MigrationTests` um teste que
  abre o banco da versão anterior em disco. Editar a versão publicada no lugar faz o estágio não migrar nada, e o banco
  instalado não abre; antes da primeira publicação, mude a versão atual no lugar. O `StoreFactory` abre pelo
  CoreKitPersistence: banco que não abre mostra a tela de recuperação e nunca é apagado.
- **Nome do `@Model`** é o nome da entidade no banco (`ItemRecord`; o domínio é `Item`): num app publicado, nunca
  renomeie a classe sem migração.
- Online: `KeyedResource`/`PagedResource` com `mapError: ServerFailure.map`, um `SessionCache` montado em
  `sessionCaches.keep(...)` (garantido: `SessionCacheRegistrationTests`). Gravação online: servidor primeiro, depois o
  cache; timeout ou cancelada no ar faz `invalidate()`.
- **Cancelamento não é falha:** o `mapError` de todo repositório e motor é o `ServerFailure.map`, que devolve `nil` para
  `CancellationError`, `URLError.cancelled` e `NetworkClientError.requestCancelled`. Um `mapError` que esquece um deles
  mostra erro quando o usuário só saiu da tela.
- Meio a meio: `SyncSubject` + fila (`queue(_:)` no mesmo save) + `pushPending()`; o `apply` grava dados e estado num
  save só.
- Protocolo só onde há troca real (o store é a classe concreta; o mock é subclasse em memória); `protocol XRepository`
  só com `XRepositoryMock` em `Tests/Mocks/` (garantido: Harmonize). Método que o mock sobrescreve fica na classe.
- Dublê fora do main actor guarda o estado atrás de um lock (`OSAllocatedUnfairLock`) (garantido: Harmonize). Dado de
  mentira do Release nunca aponta para a rede (garantido: AT). Nada sai para a internet fora do app de verdade.
- `ISO8601DateFormatter` vira `Date.ISO8601FormatStyle`; `RetryPolicy.none` por extenso (garantido: lint).

Fonte: `ARQUITETURA.md`, "Dados", "Os três jeitos de um assunto" e "A rede".
