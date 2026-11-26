---
paths:
  - "Android/app/src/main/kotlin/**/core/**"
---
# Serviços e analytics (Android)

- `core/<assunto>/`: sistema e terceiros (`settings/AppSettings`, `analytics/AppEvent`, `locale/AppLocale`).
  `SharedPreferences` só em `core/` e `di/` (garantido: AT).
- Analytics pelo CoreKit-Android: a lista fechada `AppEvent`, nunca dado que identifique alguém; a chave dos Ajustes
  para todos os motores.

Fonte: `ARQUITETURA.md`, "Camadas" e "Analytics".
