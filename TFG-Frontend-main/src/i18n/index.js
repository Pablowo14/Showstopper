import storage from '../lib/storage';
import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';
import { resources } from './resources';

const STORAGE_KEY = 'appLanguage';

/**
 * Inicializa i18next con recursos y idioma persistido (o español por defecto).
 * @returns {Promise<import('i18next').i18n>}
 */
export async function initI18n() {
  if (i18n.isInitialized) return i18n;

  let stored = null;
  try {
    stored = await storage.getItem(STORAGE_KEY);
  } catch {
    stored = null;
  }

  const lng = stored || 'es';

  await i18n.use(initReactI18next).init({
    resources,
    lng,
    fallbackLng: 'es',
    interpolation: { escapeValue: false },
    compatibilityJSON: 'v4',
  });

  return i18n;
}

/**
 * Cambia el idioma activo y lo persiste en storage.
 * @param {string} lng código de idioma (p. ej. `es`, `en`)
 * @returns {Promise<void>}
 */
export async function setAppLanguage(lng) {
  await i18n.changeLanguage(lng);
  try {
    await storage.setItem(STORAGE_KEY, lng);
  } catch {
    // ignore
  }
}

/**
 * Devuelve el idioma activo de la aplicación.
 * @returns {string}
 */
export function getAppLanguage() {
  return i18n.language || 'es';
}
