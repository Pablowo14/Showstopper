\# Showstopper  — Plataforma de Torneos de League of Legends



> \*\*Proyecto de Fin de Ciclo\*\* · Técnico Superior en Desarrollo de Aplicaciones Web (DAW)

> \*\*Autor:\*\* Pablo Vázquez González (\[@Pablowo14](https://github.com/Pablowo14))



\*\*Showstopper\*\* es una plataforma web \*Fullstack\* con enfoque \*mobile-first\* diseñada para la gestión integral de equipos, torneos competitivos, generación de cuadros (\*brackets\*) y automatización de resultados. El ecosistema cuenta con integraciones oficiales con la \*\*API de Riot Games\*\* (para la obtención de datos de partidas en tiempo real) y un \*\*Bot de Discord\*\* para la comunicación automatizada con los jugadores.



\---



\##  Estructura del Monorepo



Para facilitar el despliegue y la arquitectura limpia, el proyecto se ha unificado en una estructura de monorepo:



```text

Showstopper/

├── backend/      # API REST construida con Spring Boot, seguridad JWT y lógica de negocio.

├── frontend/     # Cliente SPA interactivo desarrollado con React, Vite y Tailwind CSS.

├── starlight/    # Portal de documentación técnica detallada generado con Astro Starlight.

└── README.md     # Guía principal de acceso y arranque rápido.

