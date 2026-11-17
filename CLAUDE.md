# Teste App

App de exemplo do padrão.

- **Arquitetura: [`ARQUITETURA.md`](ARQUITETURA.md)** (camadas, pastas, DI, navegação, dados, testes, onde pôr uma
  coisa nova). Segue a seção "Arquitetura de apps iOS e Android (padrão do Homer)" do `CLAUDE.md` global. Mudou a
  organização, atualize lá. Este arquivo fica só com o que é deste projeto.
- Esqueleto gerado pela skill `novo-app-ios` em 2026-11-17. Bundle ID `com.romulomga.testeapp`, time `385J8EY5CD`.

## Decisões da entrevista (2026-11-17)

<!-- Preencha com as respostas da entrevista: plataforma e versão mínima, aparelhos, público e idiomas, o que copiar da
base e o que muda, arquitetura e bibliotecas, monetização, backend e dados, permissões e segundo plano, distribuição,
o que fica fora da v1. -->

## Flags de launch (Debug, lidas só em `App/DependencyContainer/DependencyContainer+Launch.swift`)

- `--uitests`: container de preview (banco em memória, ajustes limpos, sem analytics).
- `--seed`: dados fictícios (`seedSamples()` em `App/DependencyContainer/DependencyContainer+Preview.swift`).
- `--force-degraded-store`: a tela de recuperação do banco.
- Hospedando os testes de unidade, o app sobe no container de preview, sem abrir o banco do simulador nem o Firebase.

## Armadilhas

- **XcodeGen:** edite o `iOS/App/project.yml`, nunca o `.pbxproj`; criou, moveu ou apagou arquivo, rode
  `xcodegen generate` em `iOS/App`. Esvaziou uma pasta (moveu ou apagou o último arquivo), apague a pasta antes de
  gerar: o Finder deixa um `.DS_Store` nela, e o XcodeGen cria um grupo vazio para ela no projeto.
- **Banco versionado:** campo novo num `@Model` é um `SchemaV2` + estágio no `MigrationPlan`; o `SchemaV1` não se
  edita. O `StoreFactory` abre pelo CoreKitPersistence: banco que não abre mostra a tela de recuperação e nunca é
  apagado.
- **Primeiro quadro no `init` da ViewModel:** a busca do store lê propriedades do `@Model` para montar o `Item`, e isso
  registra observação no body que monta a tela (o SwiftData não tem leitura sem observação, como o `untrackedSnapshot`
  do cache do Homer). O efeito é só um redesenho a mais do pai quando o dado lido muda; o estado da tela continua vindo
  do `observe()`. Leia ali só o que a tela mostra no primeiro quadro.
- **Nome do `@Model`:** é o nome da entidade no banco. No esqueleto, `ItemRecord` (o domínio é `Item`); num app já
  publicado, nunca renomeie a classe sem migração.
- **Leitura no fluxo sem a ViewModel:** a leitura passada a `store.values` captura só o store (`{ [store] in store.items() }`), para
  a ViewModel ir embora quando a tela sai.
- **Título da barra:** fica no nível de fora da tela (`.navigationTitle(...)` no body, não dentro de um `if`), senão o
  título grande nasce pequeno.
- **Firebase:** só liga com `iOS/App/Resources/GoogleService-Info.plist` (fora do git), que o dono baixa do console;
  sem ele, o motor do CoreKit fica desligado e o app roda normal. O app não depende do pacote do Firebase direto: só
  do `CoreKitFirebase`.
- **Prova de regra do teste de arquitetura:** com uma violação plantada, o `xcodebuild test -only-testing:…` às vezes
  trava depois de relatar a falha esperada. Rode com timeout, leia o log, encerre só esse `xcodebuild` e confira que o
  arquivo plantado voltou ao original antes de commitar (um `git checkout` encadeado já desfez edição não commitada).
- **String Catalog:** o `xcodebuild` da linha de comando não grava no `Localizable.xcstrings`; compile no Xcode (ou use
  o `StringCatalogEdit` do MCP do Xcode) e commite o arquivo.
- **Cor do app:** o asset é `Accent` (não `AccentColor`); o `.tint` vem do `.dsTheme(.default)` na raiz.
- **Publicação:** fastlane (`fastlane/`), com a chave da App Store Connect em `fastlane/.env` (fora do git).

## Comandos

```sh
cd iOS/App && xcodegen generate
xcodebuild -project TesteApp.xcodeproj -scheme TesteApp -destination 'platform=iOS Simulator,id=<UUID>' test
xcodebuild -project TesteApp.xcodeproj -scheme TesteAppUITests -destination 'platform=iOS Simulator,id=<UUID>' test
```
