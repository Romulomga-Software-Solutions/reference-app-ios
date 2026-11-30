---
paths:
  - "App/project.yml"
  - "App/**/*.entitlements"
  - ".swiftlint.yml"
  - ".swiftlint.baseline.json"
  - "fastlane/**"
  - "Tools/**"
  - ".github/**"
  - "Scripts/**"
---
# Projeto (iOS)

- XcodeGen: o `.xcodeproj` é gerado e fica fora do git, menos o `Package.resolved`. Edite o `App/project.yml`, nunca o
  `.pbxproj`; criou, moveu ou apagou arquivo, `xcodegen generate` em `App` (o hook roda sozinho num arquivo novo).
  Esvaziou uma pasta (moveu ou apagou o último arquivo), apague a pasta antes de gerar: o Finder deixa um `.DS_Store`
  nela, e o XcodeGen cria um grupo vazio para ela no projeto.
- Mudou a versão de um pacote no `project.yml`: abra o projeto (ou `xcodebuild -resolvePackageDependencies`) e commite
  o `Package.resolved`; o CI resolve só por ele e falha se ele não atende ao `project.yml` (decisão 51).
- CI (`.github/workflows/`): só actions do GitHub, na versão que roda em Node 24 (`actions/checkout@v7`,
  `actions/upload-artifact@v7`); runner self-hosted, um job por vez; o que o runner precisa é conferido pelo
  `Scripts/ci_tools.sh`.
- O CI não deixa processo vivo no runner, que é dividido com os jobs do Android (decisão 56): todo job termina com o
  passo "Encerrar simuladores e processos" (`if: always()`, `python3 Scripts/ci_simulator.py down`), o último do job.
  Job novo ganha o mesmo passo; simulador novo do CI (outro nome) entra no `OURS` do script. A limpeza vai só por
  nome, pelo `RUNNER_TRACKING_ID` e pela pasta do job: nunca `simctl shutdown all` nem `pkill`/`killall` por nome,
  e um clone `XMR-<pid>-…` com a ferramenta viva é de outro job e fica.
- Mudar o `project.yml`, um entitlement ou o `.swiftlint.yml` pede o ok do dono (o `settings.json` pergunta).
- SwiftLint: `.swiftlint.yml` na raiz, `--strict` com a baseline `.swiftlint.baseline.json` (só o que é novo falha);
  roda também no build. Regra nova de texto entra como `custom_rules`, com mensagem que diz o que fazer. Atualizar a
  baseline só com o ok do dono.
- Segundo plano: o id do `BGTaskSchedulerPermittedIdentifiers` e o do código mudam juntos.
- Firebase só com o `GoogleService-Info.plist` (fora do git). Publicação pelo fastlane: confirme com o dono antes de
  `upload`, `beta` ou `release`. O build exige árvore limpa e o commit no GitHub; o `upload` e o `release` criam e
  enviam as tags `v<versão>+<build>` e `v<versão>`.
- GitHub flow: branch curta a partir da `main` e PR com o CI verde; nunca commit direto na `main`.

Fonte: `CLAUDE.md`, "Em qualquer tarefa" e "Comandos"; `ARQUITETURA.md`, "Projeto"; decisões 50, 51 e 56.
