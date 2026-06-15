---
title: Base de Datos
description: Diagrama Entidad-Relación y detalles de integridad.
---

## Diagrama Entidad-Relación

Modelo alineado con las **entidades JPA** en ejecución (`ddl-auto: validate`). Los scripts en `src/main/resources/db/migration/` documentan la evolución del esquema y deben ejecutarse **manualmente** en MySQL (no hay Flyway en el arranque de la app).

| Script | Contenido principal |
|--------|---------------------|
| `V1__Base_Schema.sql` | Tablas base (`users`, `teams`, torneos…) |
| `V2__Matches_and_Riot_Integration.sql` | Partidos, campos Riot en `users` |
| `V3__Performance_and_Integrity.sql` | Índices y triggers de referencia |
| `V4__Discord_Username.sql` | Columna `discord_username` en `users` |

```mermaid
erDiagram
    USER ||--o| TEAM : "capitán (captain_id)"
    USER ||--o{ TEAM_MEMBER : "miembro"
    TEAM ||--o{ TEAM_MEMBER : "tiene"
    TEAM ||--o{ TOURNAMENT_PARTICIPANT : "inscrito"
    TOURNAMENT ||--o{ TOURNAMENT_PARTICIPANT : "participantes"
    TOURNAMENT ||--o{ MATCH : "partidos"
    TEAM ||--o{ MATCH : "team_a"
    TEAM ||--o{ MATCH : "team_b"
    TEAM ||--o{ MATCH : "winner"

    USER {
        int id PK
        string username UK
        string email UK
        string password_hash
        string role "USER|ADMIN"
        boolean enabled
        string riot_puuid
        string riot_summoner_name
        string riot_region
        int profile_icon_id
        string rank_tier
        string rank_division
        int solo_wins
        int solo_losses
        int arena_elo
        string discord_id
        string discord_username "nombre visible Discord"
        datetime created_at
    }

    TEAM {
        int id PK
        string name UK
        string tag UK
        int captain_id FK
        boolean active
        string logo_url
    }

    TEAM_MEMBER {
        int id PK
        int team_id FK
        int user_id FK "UK"
        string position "TOP|JUNGLE|..."
        datetime joined_at
    }

    TOURNAMENT {
        int id PK
        string name
        text description
        datetime start_date
        string status "DRAFT|OPEN|ONGOING|FINISHED"
        string format "SINGLE_ELIMINATION|..."
        int max_teams
        string prize_pool
        datetime created_at
    }

    TOURNAMENT_PARTICIPANT {
        int id PK
        int tournament_id FK
        int team_id FK
        datetime registered_at
    }

    MATCH {
        int id PK
        int tournament_id FK
        int round
        int position
        int team_a_id FK
        int team_b_id FK
        int score_a
        int score_b
        int winner_team_id FK
        string status "PENDING|ONGOING|FINISHED"
        string riot_match_id
        datetime scheduled_at
        datetime created_at
    }
```

## Reglas de negocio relevantes (BD + aplicación)

1. **Un usuario, un equipo:** `team_members.user_id` es único → un jugador solo puede estar en un equipo.
2. **Capitán:** `teams.captain_id` referencia a `users.id`.
3. **Inscripción a torneo:** tabla `tournament_participants`; validación en servicio (5 miembros, Riot vinculado, torneo `OPEN`).
4. **Límite de equipos:** comprobado en `TournamentParticipantService`; script de trigger de referencia en `V3__Performance_and_Integrity.sql`.
5. **Bracket:** tabla `matches` con `round`, `position`, equipos A/B, ganador y estado.

## Índices

Definidos en entidades JPA (`@Index`) y reforzados en `V3__Performance_and_Integrity.sql`:

- `users`: `email`, `username`, `riot_puuid`
- `tournaments`: `status`, `start_date`
- `matches`: `tournament_id + round`, `status`

## Integridad referencial

- `ON DELETE CASCADE` en participantes y partidos ligados al torneo.
- `ON DELETE SET NULL` en equipos de un match si se elimina el equipo (según FK del script V2).
- Cuentas desactivadas: campo `users.enabled` (login bloqueado vía Spring Security `DisabledException`).



