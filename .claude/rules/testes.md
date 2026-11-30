---
paths:
  - "App/Tests/**"
  - "App/UITests/**"
  - "Tools/ArchitectureRules/**"
---
# Testes (iOS)

- **Teste que falha nunca é apagado, pulado nem afrouxado para passar** (dono, 26/11): conserte o código. Tirar um
  `@Test` ou uma asserção, ou acrescentar `.disabled`, só com o motivo dito na resposta (aviso: hook do fim da
  tarefa). A baseline das regras de arquitetura só diminui; mexer em `Tools/ArchitectureRules/` pede o ok do dono
  (o `settings.json` pergunta).
- **Mutação antes do pronto** (dono, 27/11): no fim da feature, `Scripts/mutation.sh` nos arquivos mudados do escopo
  (domínio, ViewModels e, em Data, repositórios, DTOs e escritas do store). Meta: 80 % por arquivo e nenhum
  sobrevivente novo num arquivo em 100 % (`Scripts/mutation-perfect.txt`). Sobrevivente se resolve com teste novo ou
  asserção mais forte no teste espelho, nunca mudando o código de produção; equivalente só entra no
  `Scripts/mutation-equivalents.tsv` (uma linha de motivo) com o ok do dono. Acima de 30 min estimados o script para:
  pergunte ao dono antes do `--yes`. Nunca num hook. O andamento, uma linha a cada 30 s (feitos, mortos,
  sobreviventes, previsão de término), é o `Scripts/mutation-progress.sh` em outro terminal (só iOS: a rodada leva
  horas no simulador; o PIT do Android roda em minutos). O fluxo inteiro (casos, testes primeiro, implementação,
  mutação) é a skill `testes-primeiro`, que também diz como instalar a ferramenta numa máquina nova.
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
- **Regra de arquitetura nova** entra em `Tools/ArchitectureRules` (texto pelo `ArchitectureCheck`, estrutura pelo
  Harmonize) junto com o texto do arquivo de regra e do `ARQUITETURA.md`, com a violação plantada que a prova e a forma
  permitida; violação antiga vai para uma baseline que só diminui.
- **Prova de regra:** plante a violação num arquivo, rode `swift test --package-path Tools/ArchitectureRules` e
  desfaça; confira que o arquivo plantado voltou ao original antes de commitar (um `git checkout` encadeado já desfez
  edição não commitada, e não desfaz arquivo novo).
- **Harmonize em paralelo trava:** as suítes que usam o Harmonize sobre o disco são `@Suite(.serialized)` (o cache de
  arquivos dele roda em `concurrentPerform`); um teste novo dele entra numa dessas suítes.

Fonte: `ARQUITETURA.md`, "Testes" e "Teste de arquitetura".
