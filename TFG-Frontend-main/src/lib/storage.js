/**
 * Persistencia web (localStorage) compatible con la API de AsyncStorage usada antes.
 */
const storage = {
  /**
   * Lee un valor de localStorage.
   * @param {string} key
   * @returns {Promise<string|null>}
   */
  async getItem(key) {
    try {
      return localStorage.getItem(key);
    } catch {
      return null;
    }
  },
  /**
   * Guarda un valor en localStorage.
   * @param {string} key
   * @param {string} value
   * @returns {Promise<void>}
   */
  async setItem(key, value) {
    try {
      localStorage.setItem(key, value);
    } catch {
      // ignore
    }
  },
  /**
   * Elimina una clave de localStorage.
   * @param {string} key
   * @returns {Promise<void>}
   */
  async removeItem(key) {
    try {
      localStorage.removeItem(key);
    } catch {
      // ignore
    }
  },
};

export default storage;
