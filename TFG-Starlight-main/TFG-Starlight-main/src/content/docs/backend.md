---
title: Backend API
description: Arquitectura Spring Boot, endpoints REST, seguridad e integraciones.
---

## Stack

| Tecnología | Uso |
|------------|-----|
| **Java 17** | Lenguaje |
| **Spring Boot 3** | API REST, inyección de dependencias |
| **Spring Security + JWT** | Autenticación stateless y roles (`USER` / `ADMIN`) |
| **Spring Data JPA** | Persistencia sobre MySQL |
| **MapStruct** | Mapeo entidad ↔ DTO |
| **Springdoc OpenAPI** | Documentación interactiva (Swagger UI) |
| **JDA** | Bot de Discord (notificaciones) |
| **Riot API** | Cuentas, ranked, historial y verificación de partidas |

La API se expone bajo el context path **`/api`** (puerto **8080** por defecto).

## Estructura del código (`TFG-Backend/src/main/java/com/showstopper/api`)

```
api/
├── ShowstopperApiApplication.java
├── core/
│   ├── config/          # ApplicationConfig, CorsConfig, DataInitializer, props Discord
│   ├── exception/       # BusinessException, ResourceNotFoundException, ExternalServiceException, GlobalExceptionHandler
│   └── security/        # JWT, AuthService, filtros, OAuth Discord/Riot link
├── domain/
│   ├── model/           # Entidades JPA (User, Team, Tournament, Match…)
│   ├── repository/      # Spring Data repositories
│   └── service/         # Lógica de negocio (MatchService, RiotApiService, UserService…)
├── web/
│   ├── controller/      # REST controllers
│   └── dto/             # Request/response DTOs
```


## Seguridad

### JWT

- **Login:** `POST /api/auth/login` → token JWT (subject = email del usuario).
- El cliente envía `Authorization: Bearer <token>` en rutas protegidas.
- Filtro: `JwtAuthenticationFilter` (antes de `UsernamePasswordAuthenticationFilter`).

### Roles

| Rol | Spring Security | Uso |
|-----|-----------------|-----|
| `USER` | `ROLE_USER` | Jugador estándar |
| `ADMIN` | `ROLE_ADMIN` | Panel admin: crear torneos, gestionar usuarios, etc. |

Operaciones sensibles usan `@PreAuthorize("hasRole('ADMIN')")` (p. ej. crear torneo, listar usuarios admin).

### Rutas públicas (sin JWT)

Definidas en `SecurityConfig`:

| Patrón | Motivo |
|--------|--------|
| `/auth/**` | Registro, login, OAuth Discord |
| `/test-riot/**` | Verificación de cuenta Riot en registro |
| `/leaderboard` | Clasificación pública |
| `/players/search` | Perfil público por Riot ID |
| `/tournaments`, `/tournaments/*` | Listado y detalle de torneos |
| `/tournaments/*/participants` | Listar participantes |
| `/tournaments/*/matches` | Bracket y partidos (lectura) |
| `/swagger-ui/**`, `/v3/api-docs/**` | Documentación OpenAPI |

El resto de endpoints requieren autenticación (p. ej. `/teams/**`, `/users/me/**`, `/admin/**`).

### CORS

`CorsConfig` permite orígenes configurables (patrón `*`) para el frontend en `localhost:5173` u otro host.

## API REST (resumen de endpoints)

Prefijo base: **`http://localhost:8080/api`**

### Autenticación — `/auth`

| Método | Ruta | Auth | Descripción |
|--------|------|------|-------------|
| POST | `/auth/register` | No | Alta con validación Riot (`riotGameName`, `riotTagLine`) |
| POST | `/auth/login` | No | Devuelve JWT |
| GET | `/auth/discord/url` | No | URL OAuth (login/registro web) |
| GET | `/auth/discord/callback` | No | Callback OAuth → JWT |

### Usuario — `/users`

| Método | Ruta | Auth | Descripción |
|--------|------|------|-------------|
| GET | `/users/me` | Sí | Perfil (`isAdmin`, Riot, Discord, rango) |
| GET | `/users/me/recent-matches` | Sí | Partidas recientes (Riot) |
| GET | `/users/me/upcoming-matches` | Sí | Próximos partidos de torneo |
| POST | `/users/me/riot/link/start` | Sí | Inicia verificación Riot (icono de perfil) |
| POST | `/users/me/riot/link/confirm` | Sí | Confirma cambio de icono y vincula cuenta |
| GET | `/users/me/discord/url` | Sí | URL para vincular Discord |
| POST | `/users/me/discord/link` | Sí | Completa vínculo Discord |

### Equipos — `/teams`

| Método | Ruta | Auth | Descripción |
|--------|------|------|-------------|
| POST | `/teams` | Sí | Crear equipo (capitán) |
| GET | `/teams` | Sí | Listar equipos activos |
| GET | `/teams/me` | Sí | Mi equipo con miembros |
| POST | `/teams/join` | Sí | Unirse por ID de equipo + posición |
| PATCH | `/teams/me/position` | Sí | Cambiar posición (TOP, JUNGLE…) |
| DELETE | `/teams/me/leave` | Sí | Abandonar equipo |
| DELETE | `/teams/{teamId}/members/{userId}` | Sí | Expulsar (solo capitán) |

### Torneos — `/tournaments`

| Método | Ruta | Auth | Descripción |
|--------|------|------|-------------|
| GET | `/tournaments` | No | Listado |
| GET | `/tournaments/{id}` | No | Detalle |
| POST | `/tournaments` | Admin | Crear torneo |
| PATCH | `/tournaments/{id}/status` | Admin | Cambiar estado (`DRAFT` → `OPEN` → `ONGOING` → `FINISHED`) |

### Participantes — `/tournaments/{id}/participants`

| Método | Ruta | Auth | Descripción |
|--------|------|------|-------------|
| GET | `/tournaments/{id}/participants` | No | Equipos inscritos |
| POST | `/tournaments/{id}/participants` | Sí | Inscribir equipo (capitán; 5 miembros + Riot) |
| DELETE | `/tournaments/{id}/participants` | Sí | Desinscribir (capitán o admin) |
| DELETE | `/tournaments/{id}/participants/{participantId}` | Admin | Quitar participante |

### Partidos / bracket — `/tournaments/{id}/matches`

| Método | Ruta | Auth | Descripción |
|--------|------|------|-------------|
| GET | `/tournaments/{id}/matches` | No | Partidos del torneo |
| POST | `/tournaments/{id}/matches/generate` | Admin | Generar bracket (torneo `ONGOING`) |
| POST | `/tournaments/{id}/matches/{matchId}/report` | Admin | Reportar marcador manual |
| POST | `/tournaments/{id}/matches/{matchId}/verify-riot` | Admin | Verificar resultado vía Riot API |

### Jugadores (Riot) — `/players`

| Método | Ruta | Auth | Descripción |
|--------|------|------|-------------|
| GET | `/players/search?gameName=&tagLine=` | No | Perfil público + ranked + últimas partidas |
| GET | `/players/matches?gameName=&tagLine=&offset=&count=` | No | Paginación de historial |

### Leaderboard — `/leaderboard`

| Método | Ruta | Auth | Descripción |
|--------|------|------|-------------|
| GET | `/leaderboard` | No | Ranking interno (ELO / winrate) |

### Administración — `/admin/users`

| Método | Ruta | Auth | Descripción |
|--------|------|------|-------------|
| GET | `/admin/users` | Admin | Listado de usuarios (incluye `discordDisplayName`, Riot ID, estado) |
| PATCH | `/admin/users/{id}/enabled` | Admin | Activar / desactivar cuenta |
| POST | `/admin/users/refresh-seed-riot` | Admin | Refresca icono y ranked de usuarios seed (`email` `seed.*@showstopper.local`) vía Riot API |

El listado resuelve el **nombre visible de Discord** (`discord_username` en BD, o consulta al bot JDA / API REST con `Authorization: Bot <token>`). Si no se puede resolver, se muestra el username de la app como respaldo.

### Utilidades

| Método | Ruta | Auth | Descripción |
|--------|------|------|-------------|
| GET | `/test-riot/{name}/{tag}` | No | Comprobar que existe cuenta Riot (registro) |
| POST | `/test-riot/refresh-seed-leaderboard` | No | Igual que refresh-seed admin; solo desarrollo local |

## Estados del torneo

```text
DRAFT → OPEN → ONGOING → FINISHED
```

| Estado | Significado |
|--------|-------------|
| `DRAFT` | Borrador (admin) |
| `OPEN` | Inscripciones abiertas |
| `ONGOING` | En curso; se puede generar bracket |
| `FINISHED` | Finalizado |

## Integraciones externas

### Riot Games

- `RiotApiService`: cliente HTTP centralizado con `riotCall` y dos modos de fallo:
  - **STRICT** (`getAccount`): `ResourceNotFoundException` (404) o `ExternalServiceException` (503) si Riot no responde.
  - **LENIENT** (summoner, ligas, partidas, verify): devuelve `null` o colección vacía; el perfil en `/users/me` no falla si Riot está caído.
- `UserService.refreshRiotProfileIfLinked`: refresco opcional de icono y ranked para `/users/me`.
- Registro: valida cuenta al crear usuario (`AuthService` → `getAccount` STRICT).
- Vinculación segura: flujo **start/confirm** con cambio temporal de icono de perfil.
- Verificación de partidas de torneo: `findTournamentMatch` (lenient) + `MatchService.verifyWithRiot`.
- Rate limit Riot (429): `BusinessException` con mensaje para reintentar más tarde.

### Discord

- **OAuth:** login/registro y vínculo de cuenta (`DiscordOAuthService`). Al autenticar o vincular se guardan `discord_id` y `discord_username` (formato `usuario` o `usuario#1234` si aplica).
- **Redirects:** el cliente web envía `redirectUri` (origen actual, p. ej. `http://localhost:5173/`). Debe estar en `discord.oauth.allowed-redirect-uris` (`DISCORD_ALLOWED_REDIRECT_URIS` en `.env`). El callback OAuth en el frontend se procesa en la **raíz** (`/`), no en `/login`.
- **Resolución de nombres (admin):** `DiscordUserResolver` usa JDA si el bot está activo; si no, la API REST de Discord con token de bot (`Bot <token>`, no `Bearer`).
- **Bot (JDA):** notificaciones (p. ej. al finalizar torneo con partidos pendientes), configurable con `discord.enabled`.

## Gestión de errores

Los controladores **no envuelven** la lógica en `try/catch` salvo casos fuera de MVC (filtro JWT, arranque del bot Discord). Las reglas de negocio lanzan excepciones de dominio y `@RestControllerAdvice` las convierte en JSON uniforme.

`GlobalExceptionHandler` devuelve `ErrorResponse` (`timestamp`, `status`, `error`, `message`, `path`):

| Excepción | HTTP | Uso |
|-----------|------|-----|
| `BusinessException` | 400 | Reglas de negocio (torneo, equipos, link Riot, rate limit 429) |
| `ResourceNotFoundException` | 404 | Entidad o jugador Riot no encontrado |
| `ExternalServiceException` | 503 | Riot u otro servicio externo no disponible |
| `IllegalArgumentException` | 400 | Valores inválidos (p. ej. enum de estado de torneo) |
| `BadCredentialsException` | 401 | Login incorrecto |
| `DisabledException` | 403 | Cuenta desactivada |
| `AccessDeniedException` | 403 | Sin permisos (`@PreAuthorize`) |
| `MethodArgumentNotValidException` | 400 | Validación `@Valid` con detalle de campos |
| `Exception` (genérica) | 500 | Error inesperado (mensaje genérico al cliente) |

**Flujo típico:** `MatchService` / `TeamService` → `throw new BusinessException(...)` → handler → frontend.

**Riot:** `PlayerController` y registro delegan en `RiotApiService.getAccount` (STRICT). Historial y dashboard usan métodos LENIENT (lista vacía si falla la API). `/users/me` refresca Riot en `UserService` sin cortar la petición.

El frontend traduce mensajes habituales vía `translateBackendError.js` (ver [Frontend Web](/frontend/)). En 404 de búsqueda de jugador, las páginas públicas también comprueban el **código HTTP**, no solo el cuerpo.

## Datos de demostración

`DataInitializer` (al arrancar) **solo** crea el usuario administrador por defecto si no existe:

- Admin: `admin@showstopper.gg` / `admin123`

Torneos, equipos y jugadores del leaderboard se cargan con datos reales o scripts SQL opcionales:

- `src/main/resources/db/seed_leaderboard_players.sql` — usuarios seed con PUUID Riot para el ranking (ejecutar en MySQL; luego `POST /api/test-riot/refresh-seed-leaderboard` o `POST /api/admin/users/refresh-seed-riot` para icono y rango).

## Desarrollo local

```bash
cd TFG-Backend
# Cargar .env (JWT, MySQL, RIOT_API_KEY, Discord…)
mvn test
mvn spring-boot:run
```

| Recurso | URL |
|---------|-----|
| API | `http://localhost:8080/api` |
| Swagger UI | `http://localhost:8080/api/swagger-ui/index.html` |
| OpenAPI JSON | `http://localhost:8080/api/v3/api-docs` |

Variables típicas: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `RIOT_API_KEY`, `DISCORD_TOKEN`, `DISCORD_CLIENT_ID`, `DISCORD_CLIENT_SECRET`, `DISCORD_REDIRECT_URI`, `DISCORD_ALLOWED_REDIRECT_URIS`, `DISCORD_ENABLED`.

Migraciones SQL (orden): `V1__Base_Schema.sql` → `V2__Matches_and_Riot_Integration.sql` → `V3__Performance_and_Integrity.sql` → `V4__Discord_Username.sql`.

## Pruebas automatizadas

```bash
mvn test
```

Perfil `test` con H2 en memoria.
