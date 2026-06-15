---
title: Diseño de Software
description: Diagramas de Clases, Componentes, Secuencia y Despliegue.
---

## Diagrama de Clases (Backend)

Arquitectura en capas: **controllers** → **services** → **repositories** → entidades JPA. Integraciones en `core.security` y servicios dedicados.

<div class="class-diagram-showstopper">

```mermaid
classDiagram
    direction LR

  class AuthController
  class UserController
  class TeamController
  class TournamentController
  class TournamentParticipantController
  class MatchController
  class PlayerController
  class AdminUserController

  class AuthService
  class TeamService
  class TournamentService
  class TournamentParticipantService
  class MatchService
  class RiotApiService
  class RankingService
  class DiscordOAuthService
  class DiscordBotService
  class UserRepository

  AuthController --> AuthService
  AuthController --> DiscordOAuthService
  UserController --> RiotApiService
  UserController --> DiscordOAuthService
  TeamController --> TeamService
  TournamentController --> TournamentService
  TournamentParticipantController --> TournamentParticipantService
  MatchController --> MatchService
  PlayerController --> RiotApiService
  AdminUserController --> UserRepository
  MatchService --> RiotApiService
  TournamentService --> DiscordBotService
  AuthService --> RiotApiService

  classDef showstopper fill:#1e1235,stroke:#c9ab5a,stroke-width:2px,color:#f0e6d2
  class AuthController,UserController,TeamController,TournamentController,TournamentParticipantController,MatchController,PlayerController,AdminUserController,AuthService,TeamService,TournamentService,TournamentParticipantService,MatchService,RiotApiService,RankingService,DiscordOAuthService,DiscordBotService,UserRepository showstopper
```

</div>

## Diagrama de Componentes

```mermaid
graph TD
    SPA[Frontend React SPA - Vite]
    API[Spring Boot API /api]
    DB[(MySQL)]
    Swagger[Springdoc Swagger UI]
    Bot[Discord Bot JDA]
    Riot[Riot Games API]
    DiscordOAuth[Discord OAuth2]

    SPA -->|REST JSON + JWT| API
    SPA -.->|Documentación| Swagger
    API -->|JPA Hibernate| DB
    API -->|HTTPS| Riot
    API -->|OAuth2 + REST| DiscordOAuth
    API -->|Notificaciones| Bot
    Bot -.-> DiscordOAuth

    classDef showstopper fill:#1e1235,stroke:#c9ab5a,stroke-width:2px,color:#f0e6d2
    classDef showstopperAlt fill:#c9ab5a,stroke:#1e1235,stroke-width:2px,color:#090510

    class SPA,API,Bot,Riot,DiscordOAuth,Swagger showstopper
    class DB showstopperAlt
```

## Diagrama de Secuencia (Login)

```mermaid
sequenceDiagram
    autonumber
    participant U as Usuario
    participant F as Frontend Web
    participant B as AuthController
    participant S as AuthService
    participant D as MySQL

    U->>F: Email + contraseña
    F->>B: POST /api/auth/login
    B->>S: login()
    S->>D: Buscar por email
    D-->>S: User
    S->>S: BCrypt + JWT
    S-->>B: token
    B-->>F: 200 + JWT
    F->>F: localStorage userToken
    F-->>U: /dashboard o /admin
```

## Diagrama de Secuencia (Vinculación Riot por icono)

```mermaid
sequenceDiagram
    autonumber
    participant U as Usuario
    participant F as Frontend
    participant UC as UserController
    participant Riot as Riot API
    participant D as MySQL

    U->>F: Iniciar vinculación
    F->>UC: POST /users/me/riot/link/start
    UC->>Riot: Resolver cuenta + icono actual
    UC-->>F: icono requerido (challenge)
    U->>U: Cambia icono en cliente LoL
    F->>UC: POST /users/me/riot/link/confirm
    UC->>Riot: Comprobar icono
    UC->>D: Guardar puuid / summonerName
    UC-->>F: Perfil actualizado
```

## Diagrama de Secuencia (Generar bracket y verificar partida)

```mermaid
sequenceDiagram
    autonumber
    participant A as Admin
    participant F as Frontend
    participant MC as MatchController
    participant MS as MatchService
    participant Riot as Riot API
    participant D as MySQL

    A->>F: Torneo ONGOING → Generar bracket
    F->>MC: POST .../matches/generate
    MC->>MS: generateBracket()
    MS->>D: Crear matches ronda 1 (+ BYEs)
    MS-->>F: Bracket creado

    A->>F: Verificar con Riot
    F->>MC: POST .../matches/{id}/verify-riot
    MC->>MS: verifyWithRiot()
    MS->>Riot: Buscar custom game entre equipos
    Riot-->>MS: Resultado
    MS->>D: Actualizar scores + ganador
    MS-->>F: Match actualizado
```

## Diagrama de Despliegue

```mermaid
graph TB
    subgraph Client[Navegador]
        SPA[React build estático / CDN]
    end

    subgraph AppServer[Servidor aplicación]
        JAR[Spring Boot JAR :8080]
        BotProc[Discord Bot en mismo proceso]
    end

    subgraph Data[Datos]
        MySQL[(MySQL :3306)]
    end

    subgraph External[Externos]
        RiotCloud[Riot API]
        DiscordCloud[Discord API]
    end

    SPA -->|HTTPS /api| JAR
    JAR -->|JDBC| MySQL
    JAR --> BotProc
    JAR --> RiotCloud
    JAR --> DiscordCloud

    classDef showstopper fill:#1e1235,stroke:#c9ab5a,stroke-width:2px,color:#f0e6d2
    class SPA,JAR,BotProc,MySQL,RiotCloud,DiscordCloud showstopper
```

En desarrollo: frontend **5173** (Vite) con proxy a backend **8080**.

## Referencias

| Documento | Contenido |
|-----------|-----------|
| [Backend API](/backend/) | Listado completo de endpoints y configuración |
| [Frontend Web](/frontend/) | Cliente web y rutas |
| [Base de Datos](/base-de-datos/) | ER y reglas de integridad |
