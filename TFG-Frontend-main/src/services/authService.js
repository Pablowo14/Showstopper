/**
 * Operaciones de autenticación y perfil contra el backend.
 */
import api from './api';
import storage from '../lib/storage';

const authService = {
  /**
   * Inicia sesión y persiste el token JWT.
   * @param {string} email - Correo del usuario.
   * @param {string} password - Contraseña en texto plano (se envía al backend cifrada por HTTPS).
   * @returns {Promise<{ token?: string, [key: string]: unknown }>}
   */
  login: async (email, password) => {
    try {
      const response = await api.post('/auth/login', { email, password });
      if (response.data.token) {
        await storage.setItem('userToken', response.data.token);
      }
      return response.data;
    } catch (error) {
      throw error.response ? error.response.data : new Error('Connection error');
    }
  },

  /**
   * Registra un nuevo usuario.
   * @param {Record<string, unknown>} userData datos del formulario de registro
   * @returns {Promise<unknown>}
   */
  register: async (userData) => {
    try {
      const response = await api.post('/auth/register', userData);
      return response.data;
    } catch (error) {
      throw error.response ? error.response.data : new Error('Connection error');
    }
  },

  /**
   * Cierra sesión eliminando token y caché de usuario.
   * @returns {Promise<void>}
   */
  logout: async () => {
    await storage.removeItem('userToken');
    await storage.removeItem('userData');
  },

  /**
   * Verifica que una cuenta Riot exista (endpoint de prueba).
   * @param {string} name - Nombre del Riot ID (gameName).
   * @param {string} tag - Etiqueta del Riot ID (tagLine).
   * @returns {Promise<unknown>}
   */
  verifyRiotAccount: async (name, tag) => {
    try {
      const response = await api.get(`/test-riot/${name}/${tag}`);
      return response.data;
    } catch (error) {
      throw error.response ? error.response.data : new Error('Riot account not found');
    }
  },

  /**
   * Obtiene el perfil del usuario actual (caché local o `/users/me`).
   * @param {{ forceRefresh?: boolean }} [opts]
   * @returns {Promise<unknown>}
   */
  getCurrentUser: async (opts = {}) => {
    const { forceRefresh = false } = opts;
    try {
      if (!forceRefresh) {
        const cached = await storage.getItem('userData');
        if (cached) {
          try {
            return JSON.parse(cached);
          } catch {
            // ignore
          }
        }
      }
      const response = await api.get('/users/me');
      await storage.setItem('userData', JSON.stringify(response.data));
      return response.data;
    } catch (error) {
      throw error.response ? error.response.data : new Error('Profile error');
    }
  },
};

export default authService;
