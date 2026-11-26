---
paths:
  - "Android/app/src/test/**"
  - "Android/architecture/**"
  - "Android/benchmarks/**"
---
# Testes (Android)

- **Teste que falha nunca é apagado, pulado nem afrouxado para passar** (dono, 26/11): conserte o código. Tirar um
  `@Test` ou uma asserção, ou acrescentar `@Ignore`, só com o motivo dito na resposta (aviso: hook do fim da tarefa).
  A baseline das regras de arquitetura só diminui; mexer em `Android/architecture/` pede o ok do dono (o
  `settings.json` pergunta).
- JUnit 4 + Robolectric; o teste espelha o código (`feature/<x>/<tela>/<Tela>ViewModelTest.kt`), com o
  `MainDispatcherRule` e o `RecordingAnalyticsSink` do `corekit-testing`. Nunca `Thread.sleep` (garantido: AT).
- Capturas (Roborazzi + `screenshot-testing` do DSKit-Android): toda `XScreen` tem a sua `XScreenScreenshotTest`
  estendendo o `AppScreenshotTest`, um `captureDSScreen` por estado de `XSamples`, em claro, escuro e fonte a 200 %, com
  o ATF. Grave e confira no Mac (`recordRoborazziDebug`/`verifyRoborazziDebug`).
- **Regra de arquitetura nova** entra no `:architecture` (`./gradlew :architecture:test`, sem compilar o app): texto
  pelo `ArchitectureCheck` ou numa linha de `text-rules.tsv` (que o hook antes de gravar também lê), estrutura pelo
  Konsist; com a violação plantada que a prova e a forma permitida; violação antiga numa baseline que só diminui.
- `benchmarks/`: os geradores do baseline profile (um por aba, cobrado pelo `BuildFilesTest`), só no aparelho.

Fonte: `ARQUITETURA.md`, "Testes" e "Teste de arquitetura".
