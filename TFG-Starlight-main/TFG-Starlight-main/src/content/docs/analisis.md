---
title: Análisis de Sistemas
description: Diagramas de Casos de Uso y Actividades.
---

## Diagrama de Casos de Uso

Interacciones entre jugadores, administradores y sistemas externos (Riot, Discord).

```mermaid
graph LR
    User((Jugador))
    Admin((Administrador))
    RiotAPI[Riot Games API]
    DiscordAPI[Discord OAuth / Bot]

    UC1(Registrarse / Login)
    UC2(Login con Discord)
    UC3(Vincular Riot)
    UC4(Vincular Discord)
    UC5(Gestionar equipo)
    UC6(Inscribir equipo en torneo)
    UC7(Consultar leaderboard)
    UC8(Buscar perfil Riot público)
    UC9(Gestionar torneos)
    UC10(Generar bracket)
    UC11(Reportar resultado)
    UC12(Verificar partida con Riot)
    UC13(Gestionar usuarios)

    User --- UC1
    User --- UC2
    User --- UC3
    User --- UC4
    User --- UC5
    User --- UC6
    User --- UC7
    User --- UC8

    Admin --- UC9
    Admin --- UC10
    Admin --- UC11
    Admin --- UC12
    Admin --- UC13

    UC1 -.-> RiotAPI
    UC3 -.-> RiotAPI
    UC8 -.-> RiotAPI
    UC12 -.-> RiotAPI

    UC2 -.-> DiscordAPI
    UC4 -.-> DiscordAPI
    UC6 -.-> DiscordAPI

    classDef showstopper fill:#1e1235,stroke:#c9ab5a,stroke-width:2px,color:#f0e6d2
    classDef showstopperAlt fill:#c9ab5a,stroke:#1e1235,stroke-width:2px,color:#090510

    class User,Admin,RiotAPI,DiscordAPI showstopper
    class UC1,UC2,UC3,UC4,UC5,UC6,UC7,UC8,UC9,UC10,UC11,UC12,UC13 showstopperAlt
```

## Diagrama de Actividades — Ciclo de un torneo

```mermaid
stateDiagram-v2
    [*] --> DRAFT: Admin crea torneo
    DRAFT --> OPEN: Publicar inscripciones
    OPEN --> InscripcionEquipos: Capitanes inscriben equipo
    InscripcionEquipos --> OPEN: Mientras cupo disponible
    OPEN --> ONGOING: Admin inicia torneo
    ONGOING --> BracketGenerado: Generar bracket
    BracketGenerado --> JugarPartidas: Notificación Discord
    JugarPartidas --> ReportarOVerificar: Admin reporta o verifica Riot
    ReportarOVerificar --> BracketGenerado: Siguiente ronda
    BracketGenerado --> FINISHED: Campeón definido
    FINISHED --> [*]
```

## Diagrama de Actividades — Jugador (equipo e inscripción)

```mermaid
flowchart TD
    A[Registro / Login] --> B{¿Tiene equipo?}
    B -->|No| C[Crear o unirse a equipo]
    B -->|Sí| D[Dashboard / Mi equipo]
    C --> D
    D --> E{Torneo OPEN?}
    E -->|Sí| F[Capitán inscribe equipo]
    E -->|No| G[Consultar torneos / bracket]
    F --> G
```
