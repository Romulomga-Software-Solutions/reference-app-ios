---
paths:
  - "iOS/App/Sources/Services/**"
  - "iOS/App/Tests/Services/**"
---
# Serviços e analytics (iOS)

- `Services/<Assunto>/`: sistema e terceiros que o CoreKit não cobre (preferências em `Settings/AppSettings`, sobre o
  `UserDefaults`). Protocolo só com troca real. Notificação do sistema só é postada ou observada aqui (garantido: AT).
- Analytics é do CoreKit; o app guarda só a lista fechada `AppEvent` (`Services/Analytics/AppEvent.swift`). Parâmetros
  só contagens e chaves: nunca nome, texto digitado, endereço nem nada que identifique alguém; nem id de usuário no
  crash reporter (garantido: AT). Evento só depois de gravar.
- Quem usa recebe `analytics: any AnalyticsClient` pelo `init`; ninguém importa Firebase nem Mixpanel. As telas chegam
  pela navegação (`reportScreens`); nenhuma tela se relata.
- A chave "Enviar estatísticas de uso e falhas" (`AppSettings.analyticsEnabled`) para todos os motores de uma vez.
- Concorrência: nunca `nonisolated(unsafe)`; `@unchecked Sendable` só com o motivo ao lado (garantido: lint).

Fonte: `ARQUITETURA.md`, "Camadas" e "Analytics".
