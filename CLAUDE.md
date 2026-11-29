# Reference App (iOS)

App de exemplo do padrão, iOS. Bundle ID `com.romulomga.referenceapp`, time `385J8EY5CD`. Gerado pela skill
`novo-app-ios` em 2026-11-17 e dividido em dois repositórios em 2026-11-27 (decisão 46).

- **Padrão:** [`ARQUITETURA.md`](ARQUITETURA.md) (comece pela "O padrão em uma página", no topo) e
  [`DECISOES.md`](DECISOES.md) (o índice no topo, com a área e a relação entre as decisões). Mudou uma regra: o `ARQUITETURA.md`, o
  `DECISOES.md`, o arquivo de `.claude/rules/` do assunto e o teste de arquitetura, juntos.
- **Gêmeo:** `~/Desktop/reference-app-android` (`github.com/Romulomga-Software-Solutions/reference-app-android`). Uma
  sessão mexe só neste repositório; a tarefa que vale também para lá termina com o "Prompt para o gêmeo" (regra
  global). O `ARQUITETURA.md` e o `DECISOES.md` são o mesmo texto nos dois: o texto novo vai no prompt.
- **Regras por assunto:** `.claude/rules/` (telas, viewmodels, dados, domínio, composição, navegação, serviços, design
  system, textos, testes, projeto), carregadas quando você lê ou edita um arquivo do escopo. As armadilhas de cada
  assunto moram lá; aqui ficam só as que valem em qualquer tarefa.
- **Features de referência:** Feriados (`App/Sources/Features/Holidays/`) para leitura; o editor de Itens
  (`App/Sources/Features/Items/ItemEditor/`) para formulário e gravação.
- **Entrevista:** no esqueleto não há; a skill `novo-app-ios` registra aqui as respostas da entrevista do app novo.

## Verificação automática

| Quando | O que roda |
|---|---|
| Antes de gravar um `.swift` | Hook (`.claude/hooks/pre_edit.py`): as `custom_rules` do SwiftLint sobre o conteúdo proposto. Bloqueia o que é novo. |
| Depois de gravar | Hook: SwiftLint `--strict` com a baseline no arquivo (e `xcodegen` num `.swift` novo). |
| Ao encerrar a tarefa | Hook (`stop_check.py`): as regras de arquitetura e o lint dos arquivos mudados, commitados incluídos. Libera na terceira tentativa, com aviso. Avisa, sem bloquear, quando a tarefa tira um teste ou uma asserção, pula um teste, ou deixa o `ARQUITETURA.md` ou o `DECISOES.md` diferente do Android. |
| Em todo PR | GitHub Actions no runner self-hosted (`.github/workflows/ci.yml`): regras de arquitetura, SwiftLint, pacotes e testes de unidade. Pelo botão, o "Pesado" (`.github/workflows/heavy.yml`): testes de UI e a mutação nos mudados (decisão 50). |
| Antes de dar por pronto | As suítes inteiras (Comandos) e `Scripts/mutation.sh` nos arquivos mudados (skill `testes-primeiro`). |

O `.claude/settings.json` barra editar o projeto gerado e os segredos, e pergunta antes de mexer no `project.yml`, nos
entitlements, no lint, nas regras de arquitetura e no fastlane.

## Em qualquer tarefa

- **Branches:** GitHub flow. Antes de criar a branch, `git log --oneline origin/main..main` (commit não enviado não
  entra calado num PR); branch curta a partir da `main`, PR com o CI verde, merge por squash. Nunca commit direto na
  `main` (sem branch protection no plano grátis: a regra é do processo).
- **XcodeGen:** o `.xcodeproj` é gerado e fica fora do git, menos o `Package.resolved` (decisão 51). Depois de clonar
  ou trocar de branch, `cd App && xcodegen generate` antes de abrir o Xcode; criou, moveu ou apagou arquivo, gere de
  novo.
- **Publicação:** fastlane (`fastlane/`), com a chave em `fastlane/.env` (fora do git). Lanes `status` e `groups` (só
  leitura), `build`, `upload`, `beta` e `release`. Antes de `upload`, `beta` ou `release`, confirmar com o dono. O
  `build` recusa árvore suja ou commit fora do GitHub; o `upload` cria a tag `v<versão>+<build>` e o `release`, a
  `v<versão>`.
- **Nada sai para a internet fora do app de verdade:** previews, `--uitests` e o app que hospeda os testes usam o
  `SampleNetwork`; os testes, o `NetworkServingMock`.
- **Firebase** só liga com `App/Resources/GoogleService-Info.plist` (fora do git); sem ele, o app roda normal e o
  Release pula os dSYMs com um aviso. O app depende só do `CoreKitFirebase`, nunca do pacote do Firebase.
- **Um trabalho pesado por vez** na máquina (mutação, Gradle, UI tests): dois juntos travaram o Mac em 27/11.

## Flags de launch (Debug, lidas só em `App/Sources/App/DependencyContainer/DependencyContainer+Launch.swift`)

- `--uitests`: container de preview (banco em memória, ajustes limpos, sem analytics).
- `--seed`: dados fictícios (`seedSamples()` em `App/Sources/App/DependencyContainer/DependencyContainer+Preview.swift`).
- `--force-degraded-store`: a tela de recuperação do banco.
- `--slow-store-open`: o banco leva 3 s para abrir, para ver a tela "Preparando seus dados…".
- `--offline`: o app não vê rede. Feriados mostra o erro; Bancos mostra a cópia guardada ou, na primeira abertura,
  "Conecte-se à internet para baixar a lista".
- `--analytics-debug`: lida pela política de coleta do CoreKit (`CollectionPolicy.storeBuildsOnly`), não pelo app; liga
  a coleta num build de debug.
- Hospedando os testes de unidade, o app sobe no container de preview, sem o banco do simulador nem o Firebase.

## Comandos

```sh
swift test --package-path Tools/ArchitectureRules   # as regras de arquitetura, em segundos
swiftlint lint --strict --baseline .swiftlint.baseline.json
cd App && xcodegen generate
xcodebuild -project App/ReferenceApp.xcodeproj -scheme ReferenceApp -destination 'platform=iOS Simulator,id=<UUID>' test
xcodebuild -project App/ReferenceApp.xcodeproj -scheme ReferenceAppUITests -destination 'platform=iOS Simulator,id=<UUID>' test
```
