---
title: Frontend Web
description: Arquitectura, rutas y puesta en marcha del cliente React (Vite).
---

## Stack

| Tecnología | Uso |
|------------|-----|
| **React 19** | UI declarativa |
| **Vite 6** | Bundler y servidor de desarrollo |
| **React Router 7** | Enrutado SPA |
| **Axios** | Cliente HTTP hacia `/api` |
| **i18next** | Traducciones ES/EN (app cliente) |
| **CSS** | Estilos mobile-first por página (`*.css`) |

El frontend **no** usa React Native ni Expo: es una aplicación web estándar desplegable como estáticos (`dist/`).

## Estructura del código (`TFG-Frontend/src`)

```
src/
├── main.jsx              # Entrada: i18n + React Router
├── App.jsx               # Rutas, guards y callback OAuth Discord (raíz)
├── pages/                # Pantallas (Home, Login, Dashboard, Admin…)
├── components/           # Header, PageShell, DiscordOAuthCallbackHandler…
├── context/              # AuthContext, ToastContext
├── services/             # api.js, authService.js
├── i18n/                 # resources.js (ES/EN), init
├── lib/                  # storage (localStorage), playerProfile
├── utils/                # errorUtils, toastBus
└── styles/global.css     # Variables y layout base
```

## Rutas

| Ruta | Pantalla | Acceso |
|------|----------|--------|
| `/` | Home | Público |
| `/login`, `/register` | Autenticación | Público |
| `/tournaments` | Listado de torneos | Público |
| `/tournaments/:id` | Detalle e inscripción | Público |
| `/bracket/:tournamentId` | Bracket | Público |
| `/leaderboard` | Clasificación | Público |
| `/players` | Búsqueda de jugador | Público |
| `/players/:id` | Perfil Riot | Público |
| `/dashboard` | Panel del jugador | JWT (no admin) |
| `/teams`, `/my-team` | Equipos | JWT (no admin) |
| `/admin` | Panel administración | JWT + rol `ADMIN` |

Los guards en `App.jsx` redirigen a `/login` si no hay sesión, a `/admin` si el usuario es administrador, y bloquean `/admin` a no-admins.

## Autenticación en el cliente

- El JWT se guarda en **`localStorage`** (`userToken`).
- El perfil cacheado se guarda en `userData`.
- Axios añade `Authorization: Bearer …` en todas las peticiones excepto `/auth/*`.
- En **401/403** se limpia la sesión y se muestra un toast (sesión expirada / acceso denegado).

## Desarrollo local

```bash
cd TFG-Frontend
npm install
npm run dev
```

- App: `http://localhost:5173`
- API (proxy Vite): peticiones a `/api` → `http://127.0.0.1:8080`

Backend debe estar en marcha (`mvn spring-boot:run` en `TFG-Backend`).

### Variable de entorno

```bash
# Solo si el backend no está en localhost:8080
VITE_API_URL=http://TU_IP:8080/api npm run dev
```

## Producción

```bash
npm run build
```

La carpeta `dist/` se sirve con cualquier hosting estático (Nginx, Netlify, Vercel, etc.). Define `VITE_API_URL` en el **build** apuntando al backend desplegado.

## Diseño mobile-first

- Contenedor principal limitado (~720px en móvil, hasta ~1100px en desktop).
- Header fijo con menú hamburguesa (sidebar) para usuarios logueados.
- Panel **Admin** con layout propio (sin header global de la app cliente).
- Paleta: púrpura oscuro, dorado (`--boss-gold`) y acentos rojos en CTAs.

### Panel de administración (`/admin`)

Pestañas en español: **Torneos**, **Partidos** y **Cuentas**.

| Pestaña | Funcionalidad |
|---------|----------------|
| Torneos | Crear torneo, cambiar estado, generar bracket |
| Partidos | Reportar marcador, verificar con Riot |
| Cuentas | Listado de usuarios; búsqueda por nombre, email o **invocador Riot**; activar/desactivar (botón desactivar en rojo); línea Discord con nombre visible (`discordDisplayName`) |

**OAuth Discord (web):** tras autorizar en Discord, el redirect vuelve a la raíz de la app (`/`). `DiscordOAuthCallbackHandler` intercambia el `code` por JWT y redirige a dashboard o admin. Los redirects permitidos deben coincidir en el [Discord Developer Portal](https://discord.com/developers/applications) y en `DISCORD_ALLOWED_REDIRECT_URIS` del backend.

**Demo en móvil (misma red):** `vite.config.js` usa `host: true`; abre `http://<IP-del-PC>:5173` y añade esa URL (con `/` final) a los redirects de Discord.

## Internacionalización

- Fichero de claves: `src/i18n/resources.js`
- Idioma persistido en `localStorage` (`appLanguage`)
- Toggle **ES / EN** en el header (bandera + código)
- El panel **Admin** no está internacionalizado (textos en español)

## API backend

Contrato REST, seguridad y Swagger: [Backend API](/backend/).
