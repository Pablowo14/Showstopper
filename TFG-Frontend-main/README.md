# TFG-Frontend — Showstopper

Cliente **web mobile-first** (React 19 + Vite) para la plataforma de torneos Showstopper.

- **Ciclo:** DAW — **Alumno:** Pablo Vázquez González
- **Organización:** [ProyectoDAWPabloVazquezGonzalez](https://github.com/ProyectoDAWPabloVazquezGonzalez)
- **README principal del TFG:** [TFG-Starlight](https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Starlight#readme)
- **API:** [TFG-Backend](https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Backend)

## Instalación

```bash
npm install
npm run dev
```

- URL local: `http://localhost:5173`
- El proxy de Vite reenvía `/api` al backend en `http://127.0.0.1:8080`

Variable opcional si el backend no está en localhost:

```bash
VITE_API_URL=http://<IP>:8080/api npm run dev
```

## Otros comandos

```bash
npm run build    # producción → dist/
npm run preview  # previsualizar build
```

## Documentación

Diagramas, casos de prueba y guion de defensa: sitio Starlight en [TFG-Starlight](https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Starlight).

## Licencia

Código bajo [MIT License](./LICENSE) — © 2026 Pablo Vázquez González.
