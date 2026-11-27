# Reference App (iOS)

App de exemplo do padrão, iOS. O gêmeo Android é o [`reference-app-android`](https://github.com/Romulomga/reference-app-android).

| Documento | Para quê |
|---|---|
| [`ARQUITETURA.md`](ARQUITETURA.md) | Camadas, pastas, DI, navegação, dados e testes, no iOS e no Android, e onde pôr uma coisa nova |
| [`DECISOES.md`](DECISOES.md) | O porquê de cada escolha, o que foi descartado e o que muda nos apps |
| [`CLAUDE.md`](CLAUDE.md) | Decisões da entrevista, flags de launch e armadilhas deste projeto |

## Rodar

```sh
cd App && xcodegen generate                                    # depois de mexer no project.yml ou criar arquivos
xcodebuild -project ReferenceApp.xcodeproj -scheme ReferenceApp \
  -destination 'platform=iOS Simulator,id=<UUID>' test         # testes do app
swift test --package-path Tools/ArchitectureRules              # as regras de arquitetura (na raiz do repositório)
```

Flags de launch (Debug): a lista fica no [`CLAUDE.md`](CLAUDE.md), num lugar só.

Todos os direitos reservados.
