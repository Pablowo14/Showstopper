// @ts-check
import { defineConfig } from 'astro/config';
import starlight from '@astrojs/starlight';
import mermaid from 'astro-mermaid';
import { showstopperMermaidConfig } from './src/config/mermaid-theme.js';

// https://astro.build/config
export default defineConfig({
	integrations: [
		mermaid({
			theme: 'base',
			autoTheme: false,
			mermaidConfig: showstopperMermaidConfig,
		}),
		starlight({
			title: 'Showstopper - TFG DAW',
			customCss: [
				'./src/styles/custom.css',
			],
			social: [
				{ icon: 'github', label: 'Organización', href: 'https://github.com/ProyectoDAWPabloVazquezGonzalez' },
				{ icon: 'github', label: 'Backend', href: 'https://github.com/ProyectoDAWPabloVazquezGonzalez/TFG-Backend' },
			],
			sidebar: [
				{
					label: 'Documentación Técnica',
					items: [
						{ label: 'Introducción', slug: 'intro' },
						{ label: 'Frontend Web', slug: 'frontend' },
						{ label: 'Backend API', slug: 'backend' },
						{ label: 'Análisis de Sistemas', slug: 'analisis' },
						{ label: 'Diseño de Software', slug: 'diseno' },
						{ label: 'Base de Datos', slug: 'base-de-datos' },
					],
				},
			],
		}),
	],
});
