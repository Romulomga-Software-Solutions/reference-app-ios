---
paths:
  - "Android/app/src/main/kotlin/**/designsystem/**"
  - "Android/app/src/main/kotlin/**/feature/**/*Screen.kt"
---
# Design system e visual (Android)

- Layout segue o Material 3 pelo DSKit-Android; a paridade com o iOS é de conteúdo e comportamento.
- Fora de `designsystem/`: nunca `Color(0x…)`, `N.sp` nem `padding(N.dp)` (use `DSTheme.colors`, `DSTheme.typography`,
  `DSSpacing`), nem `Icons.Filled…` do Material (use o `AppIcons`/`DSIcons`), nem `!!` em produção (garantido: hook
  antes de gravar + `:architecture` `theSourcesFollowTheTextRules`, de `text-rules.tsv`).
- Componente recebe valores e callbacks, nunca o `Navigator` nem uma ViewModel (garantido: AT).
- Extensão só se se justifica (decisão 42); o DSKit-Android é submódulo, nunca editado daqui.

Fonte: `ARQUITETURA.md`, "Telas e ViewModels" e "Onde pôr uma coisa nova".
