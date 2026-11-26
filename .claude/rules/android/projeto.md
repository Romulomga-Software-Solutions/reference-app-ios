---
paths:
  - "Android/build-logic/**"
  - "Android/**/*.gradle.kts"
  - "Android/gradle/**"
  - "Android/.editorconfig"
---
# Projeto (Android)

- Configuração de build só nos convention plugins de `build-logic/convention` (`referenceapp.*`); o `build.gradle.kts`
  de um módulo só aplica plugins e declara o que é dele; nada de `buildSrc` nem `apply(from = …)`; toda versão no
  `gradle/libs.versions.toml` (garantido: `BuildFilesTest`). Mudar `build-logic/` ou o catálogo pede o ok do dono.
- CoreKit-Android e DSKit-Android são submódulos numa tag, nunca editados daqui (bloqueado no `settings.json`).
- ktlint pelo plugin `.ktlint` (`ktlintFormat` corrige; o `ktlintClasspath` grava o classpath que o hook usa para um
  arquivo só); Android Lint com aviso como erro.
- O baseline profile do git é o da loja; mudou uma aba ou a abertura, regenere no aparelho e commite.
- Sem CI por enquanto: as tarefas rodam na máquina.

Fonte: `ARQUITETURA.md`, "Projeto"; `CLAUDE.md`, "Armadilhas".
