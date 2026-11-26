---
paths:
  - "iOS/App/Tests/**"
  - "iOS/App/UITests/**"
  - "iOS/Tools/ArchitectureRules/**"
---
# Testes (iOS)

- **Teste que falha nunca é apagado, pulado nem afrouxado para passar** (dono, 26/11): conserte o código. Tirar um
  `@Test` ou uma asserção, ou acrescentar `.disabled`, só com o motivo dito na resposta (aviso: hook do fim da
  tarefa). A baseline das regras de arquitetura só diminui; mexer em `iOS/Tools/ArchitectureRules/` pede o ok do dono
  (o `settings.json` pergunta).
- Swift Testing; `Tests/` espelha `Sources/`, com o nome da tela ou da parte; `Mocks/` só dublês. Toda ViewModel tem o
  seu teste no espelho (garantido: Harmonize).
- O teste da ViewModel fica com o que é dela (estado derivado, textos, validação, qual ação chama o quê, trava, falha
  que avisa e mantém a tela, a ViewModel solta ao sair); não repete a regra do store nem a do CoreKit.
- "Dois toques": segure o pedido no portão do dublê (`network.hold()`, `waitingCount == 1`, segundo toque, `release()`),
  nunca um atraso. O dublê cancela como a rede (`NetworkClientError.requestCancelled`).
- Esperas: `eventually`, `waitUntil`, `holdsThroughout` (CoreKitTesting); nunca `Task.sleep` nem `Task.yield()`
  contados (garantido: AT).
- Rede nos testes: `NetworkServingMock`; nada bate na BrasilAPI de verdade. O store dos testes é o real em memória
  (`ReferenceAppStoreMock`, `failsSave`).
- **Regra de arquitetura nova** entra em `iOS/Tools/ArchitectureRules` (texto pelo `ArchitectureCheck`, estrutura pelo
  Harmonize) junto com o texto do arquivo de regra e do `ARQUITETURA.md`, com a violação plantada que a prova e a forma
  permitida; violação antiga vai para uma baseline que só diminui.

Fonte: `ARQUITETURA.md`, "Testes" e "Teste de arquitetura".
