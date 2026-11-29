# Reference App (iOS)

App de exemplo do padrão, iOS. O gêmeo Android é o [`reference-app-android`](https://github.com/Romulomga/reference-app-android).

| Documento | Para quê |
|---|---|
| [`ARQUITETURA.md`](ARQUITETURA.md) | Camadas, pastas, DI, navegação, dados e testes, no iOS e no Android, e onde pôr uma coisa nova |
| [`DECISOES.md`](DECISOES.md) | O porquê de cada escolha, o que foi descartado e o que muda nos apps |
| [`CLAUDE.md`](CLAUDE.md) | O que vale em toda tarefa do Claude Code: verificação, flags de launch e comandos |
| [`.claude/rules/`](.claude/rules) | Uma regra por assunto, com as armadilhas dele, carregada quando o Claude Code toca num arquivo do escopo |

## Rodar

```sh
cd App && xcodegen generate                                    # depois de clonar, trocar de branch, mexer no project.yml ou criar arquivos
xcodebuild -project ReferenceApp.xcodeproj -scheme ReferenceApp \
  -destination 'platform=iOS Simulator,id=<UUID>' test         # testes do app
swift test --package-path Tools/ArchitectureRules              # as regras de arquitetura (na raiz do repositório)
```

## CI

GitHub Actions num runner self-hosted (labels `self-hosted`, `macOS`), com Xcode, `xcodegen`, `swiftlint` e, para a
mutação, o `swift-mutation-testing` em `~/.local/bin` (comando na skill `testes-primeiro`).

- **CI** (`.github/workflows/ci.yml`): em todo PR e pelo botão. Regras de arquitetura, SwiftLint e testes de unidade.
- **Pesado** (`.github/workflows/heavy.yml`): só pelo botão (Actions > Pesado > Run workflow). Testes de UI e a
  mutação nos arquivos mudados contra a main.

Branches: GitHub flow. Trabalho numa branch curta, PR para a `main` com o CI verde (obrigatório) e merge. Cada build
do TestFlight é a tag `v<versão>+<build>`; o build mandado para revisão, a `v<versão>`.

Flags de launch (Debug): a lista fica no [`CLAUDE.md`](CLAUDE.md), num lugar só.

Todos os direitos reservados.
