# Reference App

App de exemplo do padrão.

| Documento | Para quê |
|---|---|
| [`ARQUITETURA.md`](ARQUITETURA.md) | Camadas, pastas, DI, navegação, dados e testes, no iOS e no Android, e onde pôr uma coisa nova |
| [`DECISOES.md`](DECISOES.md) | O porquê de cada escolha, o que foi descartado e o que muda nos apps |
| [`CLAUDE.md`](CLAUDE.md) | Decisões da entrevista, flags de launch e armadilhas deste projeto |

## Rodar

```sh
cd iOS/App && xcodegen generate                                # depois de mexer no project.yml ou criar arquivos
xcodebuild -project ReferenceApp.xcodeproj -scheme ReferenceApp \
  -destination 'platform=iOS Simulator,id=<UUID>' test         # testes do app (com o de arquitetura)
```

Android (`Android/`, JDK 21; os submódulos DSKit-Android e CoreKit-Android precisam estar baixados):

```sh
git submodule update --init                                    # uma vez, depois do clone
cd Android
./gradlew :build-logic:convention:check ktlint :app:lintDebug \
  :app:testDebugUnitTest :app:verifyRoborazziDebug \
  :app:assembleRelease :benchmarks:assemble                    # a suíte de antes de cada envio (sem CI)
./gradlew :app:recordRoborazziDebug                            # grava de novo as capturas (no Mac), depois de mudar uma tela
./gradlew :app:generateReleaseBaselineProfile                  # regenera o perfil num aparelho conectado, antes de uma versão de loja
./gradlew :benchmarks:connectedBenchmarkReleaseAndroidTest     # as medições (abertura a frio e troca de aba), num aparelho
```

Flags de launch (Debug): a lista fica no [`CLAUDE.md`](CLAUDE.md), num lugar só.

Todos os direitos reservados.
