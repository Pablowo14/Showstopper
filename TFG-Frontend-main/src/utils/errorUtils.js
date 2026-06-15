/**
 * Extrae y traduce mensajes de error de Axios / backend.
 */
import i18n from 'i18next';
import { getBackendErrorKey, translateBackendMessage } from './translateBackendError';

/**
 * Extrae el mensaje crudo de un error de Axios o similar.
 * @param {unknown} error
 * @returns {string|null}
 */
function extractRawMessage(error) {
  if (!error) return null;

  if (error.response) {
    const data = error.response.data;
    if (typeof data === 'string' && data.length > 0) return data;
    if (data?.message) return data.message;
    if (data?.error) return typeof data.error === 'string' ? data.error : null;
    return null;
  }

  if (error.message && typeof error.message === 'string') return error.message;
  return null;
}

/**
 * Clave i18n del error de backend, si está mapeada.
 * @param {unknown} error
 * @returns {string|null}
 */
export function getBackendErrorKeyFromError(error) {
  return getBackendErrorKey(extractRawMessage(error));
}

/**
 * Extrae el mensaje de error legible y lo traduce según el idioma activo.
 * @param {unknown} error
 * @returns {string}
 */
export function getErrorMessage(error) {
  if (!error) return i18n.t('errors.unexpected');

  const raw = extractRawMessage(error);
  if (raw) {
    const translated = translateBackendMessage(raw);
    if (translated) return translated;
    return raw;
  }

  if (error.response) {
    return i18n.t('errors.httpStatus', {
      status: error.response.status,
      text: error.response.statusText || i18n.t('errors.serverError'),
    });
  }

  if (error.request) {
    return i18n.t('errors.network');
  }

  return i18n.t('errors.unexpected');
}
