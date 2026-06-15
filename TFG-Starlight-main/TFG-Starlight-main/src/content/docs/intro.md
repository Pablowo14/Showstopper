---
title: Introducción
description: Resumen del proyecto Showstopper.
---

## Showstopper

**Showstopper** es una plataforma **web** (mobile-first) diseñada para la gestión automatizada de torneos del videojuego *League of Legends*. El objetivo principal es eliminar la carga administrativa de reportar resultados manualmente, utilizando la API oficial de Riot Games para verificar quién ha ganado cada partida cuando está configurado.

### Características principales

- **Gestión de torneos:** Creación de brackets automáticos, estados del torneo y panel de administración.
- **Sincronización con Riot:** Los jugadores vinculan su cuenta; el sistema lee estadísticas y puede verificar resultados de partidas.
- **Mobile first:** Interfaz responsive optimizada primero para móvil (CSS con breakpoints progresivos hacia tablet y escritorio).
- **Internacionalización:** La app cliente soporta **español** e **inglés** (i18next); el panel admin permanece en español.
- **Integración con Discord:** Login OAuth (callback en la raíz de la app web), vinculación de cuenta y notificaciones mediante bot cuando una partida está lista.
- **Administración de cuentas:** el panel admin lista usuarios, permite buscar por invocador Riot y muestra el nombre de Discord vinculado.

### Repositorios del proyecto

| Repositorio | Rol |
|-------------|-----|
| [TFG-Backend](https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Backend) | API REST (Spring Boot), seguridad JWT, integraciones |
| [TFG-Frontend](https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Frontend) | SPA React + Vite, consumo de la API |
| [TFG-Starlight](https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Starlight) | Documentación técnica (este sitio) |

### Documentación técnica en este sitio

| Página | Contenido |
|--------|-----------|
| [Frontend Web](/frontend/) | Rutas, auth en cliente, despliegue Vite |
| [Backend API](/backend/) | Endpoints REST, JWT, Riot, Discord, Swagger |
| [Análisis](/analisis/) · [Diseño](/diseno/) · [Base de datos](/base-de-datos/) | Diagramas actualizados |
