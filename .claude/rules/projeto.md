---
paths:
  - "App/project.yml"
  - "App/**/*.entitlements"
  - ".swiftlint.yml"
  - ".swiftlint.baseline.json"
  - "fastlane/**"
  - "Tools/**"
---
# Projeto (iOS)

- XcodeGen: o `.xcodeproj` é gerado e fica fora do git, menos o `Package.resolved` (commite-o quando uma versão de
  pacote mudar). Edite o `App/project.yml`, nunca o `.pbxproj`; criou, moveu ou apagou arquivo, `xcodegen generate` em
  `App` (o hook roda sozinho num arquivo novo). Esvaziou uma pasta, apague-a antes de gerar.
- Mudar o `project.yml`, um entitlement ou o `.swiftlint.yml` pede o ok do dono (o `settings.json` pergunta).
- SwiftLint: `.swiftlint.yml` na raiz, `--strict` com a baseline `.swiftlint.baseline.json` (só o que é novo falha);
  roda também no build. Regra nova de texto entra como `custom_rules`, com mensagem que diz o que fazer. Atualizar a
  baseline só com o ok do dono.
- Segundo plano: o id do `BGTaskSchedulerPermittedIdentifiers` e o do código mudam juntos.
- Firebase só com o `GoogleService-Info.plist` (fora do git). Publicação pelo fastlane: confirme com o dono antes de
  `upload`, `beta` ou `release`. O build exige árvore limpa e o commit no GitHub; o `upload` e o `release` criam e
  enviam as tags `v<versão>+<build>` e `v<versão>`.
- GitHub flow: branch curta a partir da `main` e PR com o CI verde; nunca commit direto na `main`.

Fonte: `CLAUDE.md`, "Armadilhas" e "Comandos"; `ARQUITETURA.md`, "Projeto".
