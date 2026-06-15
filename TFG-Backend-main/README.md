# TFG-Backend — Showstopper API

API REST **Spring Boot** para torneos, equipos, brackets, autenticación JWT e integraciones Riot/Discord.

- **Ciclo:** DAW — **Alumno:** Pablo Vázquez González
- **Organización:** [ProyectoDAWPabloVazquezGonzalez](https://github.com/ProyectoDAWPabloVazquezGonzalez)
- **README principal del TFG (instalación completa, Figma, doc):** [TFG-Starlight](https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Starlight#readme)
- **Frontend:** [TFG-Frontend](https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Frontend)

## Instalación rápida

```bash
git clone https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Backend.git
cd TFG-Backend
# Configurar .env o application.yaml (MySQL, JWT, RIOT_API_KEY, Discord…)
mvn test
mvn spring-boot:run
```

- API: `http://localhost:8080/api`
- Swagger: `http://localhost:8080/api/swagger-ui/index.html`

## Uso

Ver `request.http` y la documentación OpenAPI. Endpoints principales bajo `/api` (auth, teams, tournaments, matches, users, players, `admin/users`).

### Base de datos

JPA usa `ddl-auto: validate`: ejecuta las migraciones en `src/main/resources/db/migration/` (**V1–V5**) sobre MySQL antes de arrancar.

| Script | Uso |
|--------|-----|
| `db/seed_leaderboard_players.sql` | 9 jugadores Riot reales (password: `password`) |
| `db/reset_demo_database.sql` | Limpia torneos/equipos/usuarios viejos; **conserva seeds** y admin |
| `db/demo_tfg_presentation.sql` | Tras el reset: equipo 4/5 + torneo OPEN (10º jugador = presentador en vivo) |

**No usar** `db/data.sql` (esquema antiguo).

#### Preparación demo / defensa TFG

```bash
cd TFG-Backend
mvn clean
# MySQL: ejecutar reset_demo_database.sql, luego demo_tfg_presentation.sql
# Si faltan seeds: seed_leaderboard_players.sql
mvn spring-boot:run
# POST http://localhost:8080/api/test-riot/refresh-seed-leaderboard
```

- Admin: `admin@showstopper.gg` / `admin123` (creado al arrancar si no existe).
- Guion HTML 15 min: [TFG-Starlight/public/guion-defensa-tfg.html](../TFG-Starlight/public/guion-defensa-tfg.html) (abrir en el navegador).

### Admin y Discord

- `GET /api/admin/users` — listado con `discordDisplayName` y datos Riot.
- `PATCH /api/admin/users/{id}/enabled` — activar/desactivar cuenta.
- OAuth Discord guarda `discord_username`; el panel admin resuelve nombres vía bot JDA o API REST (`DISCORD_TOKEN`).
- **Bot en el servidor:** invítalo con `scope=bot applications.commands` (si solo usas `scope=bot`, los `/` no aparecen). Ejemplo:  
  `https://discord.com/oauth2/authorize?client_id=TU_CLIENT_ID&permissions=2147503104&scope=bot%20applications.commands`  
  Tras arrancar el backend, los comandos se registran por servidor (inmediato) y en global (puede tardar ~1h).

## Documentación técnica

Diagramas (casos de uso, clases, ER, despliegue…) y casos de prueba: [TFG-Starlight](https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Starlight).

## Licencia

Código bajo [MIT License](./LICENSE) — © 2026 Pablo Vázquez González.

## Contacto

- Pablo Vázquez González — Pablowagon03@gmail.com — [github.com/Pablowo14](https://github.com/Pablowo14)
