# Showstopper — La arena donde los torneos no se detienen

Plataforma de gestión de torneos de *League of Legends* con automatización de resultados e integraciones externas.

- **Ciclo**: Desarrollo de Aplicaciones Web (**DAW**)
- **Alumno**: **Pablo Vázquez González**
- **Organización GitHub**: [ProyectoDAWPabloVazquezGonzalez](https://github.com/ProyectoDAWPabloVazquezGonzalez)
- **Repositorios**: [Backend](https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Backend) · [Frontend](https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Frontend) · [Starlight (doc)](https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Starlight)

## Índice

- [Introducción](#introducción)
- [Funcionalidades](#funcionalidades)
- [Tecnologías utilizadas](#tecnologías-utilizadas)
- [Guía de instalación](#guía-de-instalación)
- [Guía de uso](#guía-de-uso)
- [Enlace a la documentación](#enlace-a-la-documentación)
- [Enlace a Figma](#enlace-a-figma)
- [Despliegue](#despliegue)
- [Conclusión](#conclusión)
- [Contribuciones, agradecimientos y referencias](#contribuciones-agradecimientos-y-referencias)
- [Licencias](#licencias)
- [Contacto](#contacto)

## Introducción

**Showstopper** es una aplicación **web mobile-first** para gestionar equipos y torneos, generar brackets y reportar/verificar resultados.
El objetivo del proyecto es aplicar una arquitectura completa **full-stack** con base de datos consistente, autenticación/autorización y documentación técnica.

- **Justificación**: centralizar la gestión de torneos y reducir fricción organizativa (inscripciones, emparejamientos, resultados).
- **Objetivos**:
  - construir un backend robusto con seguridad (JWT/roles) y reglas de negocio
  - ofrecer un frontend web responsive (diseño mobile-first)
  - integrar servicios externos (Riot/Discord) cuando aporte valor
  - documentar diseño y calidad (diagramas + casos de prueba)
- **Motivación**: proyecto aplicable a un caso real y demostrable en una exposición con un enlace/QR.

## Funcionalidades

- **Autenticación**: registro y login con JWT; OAuth Discord (web); control de acceso por roles (`ADMIN` / usuario).
- **Internacionalización**: español e inglés (i18next) en la app cliente; panel admin en español.
- **Gestión de equipos**: crear equipo, unirse, cambiar posición, abandonar equipo, expulsar miembros (capitán).
- **Gestión de torneos**: listado, detalle, creación (admin), cambio de estado, brackets.
- **Panel admin — Cuentas**: listado de usuarios, búsqueda por invocador Riot, activar/desactivar cuentas, nombre de Discord visible (no solo el ID numérico).
- **Gestión de partidos**: generación de bracket, listado de matches, reporte manual de resultados.
- **Perfil y estadísticas**: dashboard del jugador, búsqueda de jugadores, leaderboard.
- **Integraciones**:
  - **Riot API**: verificación automática de resultados (según disponibilidad/configuración).
  - **Discord**: notificaciones y vinculación (según disponibilidad/configuración).
- **Documentación**: Starlight con diagramas y casos de prueba.

## Tecnologías utilizadas

- **Backend**: Java 17, Spring Boot, Spring Security (JWT), JPA/Hibernate, Validation, OpenAPI (Swagger), MapStruct.
- **Base de datos**: MySQL (producción/desarrollo), H2 (tests).
- **Frontend**: React 19, Vite 6, React Router 7, Axios, i18next / react-i18next, CSS mobile-first.
- **Documentación**: Astro + Starlight + Mermaid.
- **Control de versiones**: Git.

## Guía de instalación

Este README unifica la guía de ejecución de:

- **Backend**: `TFG-Backend`
- **Frontend**: `TFG-Frontend`
- **Documentación**: `TFG-Starlight` (este repo)

> Orden recomendado: base de datos → backend → frontend → documentación.

### Requisitos previos

- Node.js (LTS recomendado) + npm
- Java 17 + Maven
- MySQL 8 (local) o Docker (recomendado)

### 0) Seguridad de credenciales (importante)

Configura las claves mediante **variables de entorno** o ficheros fuera del repo. Variables típicas del backend:

- **MySQL**: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
- **JWT**: `JWT_SECRET`
- **Riot**: `RIOT_API_KEY`
- **Discord**: `DISCORD_TOKEN`, `DISCORD_CLIENT_ID`, `DISCORD_CLIENT_SECRET`, `DISCORD_REDIRECT_URI`, `DISCORD_ALLOWED_REDIRECT_URIS` (orígenes del frontend, p. ej. `http://localhost:5173/`, IP local, URL ngrok con `/` final), `DISCORD_ENABLED`.

Si usas un fichero `.env` en local, puedes **cargarlo en tu terminal (bash)** antes de arrancar backend/frontend:

```bash
set -a
source .env
set +a
```

### 1) Base de datos (MySQL)

#### Opción A — Docker (recomendada)

```bash
docker run --name showstopper-mysql -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=showstopper_db -p 3306:3306 -d mysql:8.0
```

#### Opción B — MySQL instalado en local

- Crea la BD `showstopper_db`
- Usuario/contraseña según tu `application.yaml` o variables de entorno
- Aplica los scripts SQL en orden (`TFG-Backend/src/main/resources/db/migration/V1` … `V4`). Sin ellos, Hibernate (`ddl-auto: validate`) no arrancará.
- Opcional: `seed_leaderboard_players.sql` para datos de prueba en el leaderboard.

### Documentación (Starlight)

En este repositorio:

```bash
npm install
npm run dev
```

- Por defecto se abre en `http://localhost:4321`.

### Backend (Spring Boot)

En `TFG-Backend`:

```bash
mvn test
mvn spring-boot:run
```

Notas:

- Configura `src/main/resources/application.yaml` con tu conexión a MySQL y variables necesarias.
- En tests se usa un perfil aislado (`application-test.yaml`) con H2 para no depender de MySQL.

Datos útiles:

- **URL base**: `http://localhost:8080`
- **Context path**: `/api` → `http://localhost:8080/api`
- **Swagger UI** (si está habilitado): `http://localhost:8080/api/swagger-ui/index.html`

### Frontend (web, mobile-first)

En `TFG-Frontend`:

```bash
npm install
npm run dev
```

- **URL de desarrollo**: `http://localhost:5173`
- El proxy de Vite reenvía `/api` al backend en `http://127.0.0.1:8080` (no hace falta CORS en local).

Otros comandos:

```bash
npm run build    # genera dist/ para producción
npm run preview  # sirve el build localmente
```

Variable opcional si el backend no está en localhost:

```bash
VITE_API_URL=http://192.168.x.x:8080/api npm run dev
```

> Para la demo en móvil (misma red Wi‑Fi), abre `http://<IP-de-tu-PC>:5173` y asegúrate de que `VITE_API_URL` apunte a la IP del backend, no a `localhost`.

## Guía de uso

Flujo recomendado para la demo:

1. **Registro/Login** (email/contraseña o Discord) y obtención de sesión (JWT).
2. **Creación de equipo** (capitán) y **unión de miembros**.
3. **Creación de torneo** (usuario `ADMIN`) y actualización de estado.
4. **Generación de bracket** y **reporte de resultados**.
5. (Opcional) **verificación con Riot** y/o **notificaciones por Discord** si está habilitado.

Rutas principales del frontend:

| Ruta | Descripción |
|------|-------------|
| `/` | Home pública |
| `/login`, `/register` | Autenticación |
| `/tournaments`, `/tournaments/:id` | Torneos |
| `/bracket/:tournamentId` | Bracket |
| `/leaderboard`, `/players` | Clasificación y búsqueda |
| `/dashboard`, `/teams`, `/my-team` | Área de jugador (requiere login) |
| `/admin` | Panel de administración |

## Enlace a la documentación

- **Repositorio (código fuente doc)**: [TFG-Starlight](https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Starlight)
- **Starlight (local)**: `npm run dev` → `http://localhost:4321` (ver [Guía de instalación](#guía-de-instalación))

## Enlace a Figma

- **Figma**: https://www.figma.com/design/c5ZG2Y0Aj6zYVI0mkWeZaJ/Showstopper?node-id=0-1&t=2OdIlbHrmD4t7ujL-1

## Despliegue

- **App web (exposición)**: **[PEGA AQUÍ LA URL PÚBLICA (o explica cómo acceder)]**
- **Notas**:
  - El frontend se despliega como sitio estático (`npm run build` → carpeta `dist/`).
  - Configura `VITE_API_URL` en el build apuntando al backend desplegado.
  - El objetivo es que el profesor pueda abrir la app desde el móvil con un enlace/QR.
  - Si el despliegue requiere ficheros (p. ej. `.env` de ejemplo), deben estar incluidos y documentados.

## Conclusión

El proyecto cumple una solución completa con backend seguro, persistencia en BD, frontend web mobile-first y documentación técnica con diagramas y casos de prueba.
Como trabajo futuro, se pueden ampliar validaciones, observabilidad, cobertura E2E y traducción completa del panel admin.

## Contribuciones, agradecimientos y referencias

- **Contribuciones**: proyecto desarrollado por **Pablo Vázquez González**.
- **Agradecimientos**: A mi equipo MTS, en especial a Mario "Jolingo" Gómez.
- **Referencias**:
  - Spring Boot / Spring Security (documentación oficial)
  - React / Vite / React Router (documentación oficial)
  - Astro / Starlight (documentación oficial)
  - Riot Developer Portal (documentación oficial)
  - Discord Developer Portal / JDA (documentación oficial)

## Licencias

El código fuente del proyecto (Backend, Frontend y documentación Starlight) se publica bajo la licencia **MIT**.

- Texto completo: [LICENSE](./LICENSE) en este repositorio (y el mismo fichero en [TFG-Backend](https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Backend) y [TFG-Frontend](https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Frontend)).
- **Copyright:** © 2026 Pablo Vázquez González.

**Contenido de terceros** (no cubierto por tu licencia de autor, salvo que indiques lo contrario):

- Datos e imágenes de **Riot Games** / **League of Legends** (API, Data Dragon, marcas): uso según [Políticas para desarrolladores de Riot](https://developer.riotgames.com/docs); no implica afiliación con Riot.
- **Discord** (OAuth, bot JDA): sujeto a los términos de Discord y a la licencia de las librerías utilizadas.
- Dependencias open source (Spring, React, Astro, etc.): cada paquete mantiene su propia licencia (consultar `pom.xml`, `package-lock.json`).

## Contacto

- **Nombre**: Pablo Vázquez González
- **Email**: Pablowagon03@gmail.com
- **GitHub/LinkedIn**: https://github.com/Pablowo14
