/**
 * Cliente HTTP Axios compartido para la API de Showstopper.
 * Añade el JWT en peticiones autenticadas, limpia sesión en 401/403
 * y muestra toasts globales en errores (salvo `config.skipErrorToast`).
 */
import axios from 'axios';
import storage from '../lib/storage';
import { emitToast } from '../utils/toastBus';
import { getErrorMessage } from '../utils/errorUtils';
import i18n from 'i18next';

const API_URL = import.meta.env.VITE_API_URL || '/api';

const api = axios.create({
  baseURL: API_URL,
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use(
  async (config) => {
    const url = config.url ?? '';
    if (url.startsWith('/auth/')) return config;
    const token = await storage.getItem('userToken');
    if (token) config.headers.Authorization = `Bearer ${token}`;
    return config;
  },
  (error) => Promise.reject(error),
);

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const skipGlobalToast = Boolean(error?.config?.skipErrorToast);

    if (error.response?.status === 401 || error.response?.status === 403) {
      await storage.removeItem('userToken');
      await storage.removeItem('userData');
      emitToast(
        error.response?.status === 403
          ? i18n.t('errors.accessDenied')
          : i18n.t('errors.sessionExpired'),
        'warning',
      );
      return Promise.reject(error);
    }

    if (!skipGlobalToast) {
      emitToast(getErrorMessage(error), 'error');
    }
    return Promise.reject(error);
  },
);

export default api;
