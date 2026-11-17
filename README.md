# Teste App

App de exemplo do padrão.

| Documento | Para quê |
|---|---|
| [`ARQUITETURA.md`](ARQUITETURA.md) | Camadas, pastas, DI, navegação, dados e testes, no iOS e no Android (planejado), e onde pôr uma coisa nova |
| [`CLAUDE.md`](CLAUDE.md) | Decisões da entrevista, flags de launch e armadilhas deste projeto |

## Rodar

```sh
cd iOS/TesteAppRules && swift test                              # regras puras
cd iOS/App && xcodegen generate                                # depois de mexer no project.yml ou criar arquivos
xcodebuild -project TesteApp.xcodeproj -scheme TesteApp \
  -destination 'platform=iOS Simulator,id=<UUID>' test         # testes do app (com o de arquitetura)
```

Flags de launch (Debug): `--uitests` (banco em memória, sem telemetria), `--seed` (dados fictícios),
`--force-degraded-store` (tela de recuperação do banco).

Todos os direitos reservados.
