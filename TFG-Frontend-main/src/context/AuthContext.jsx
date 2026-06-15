import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import storage from '../lib/storage';
import api from '../services/api';

const AuthContext = createContext(null);
const USER_CACHE_KEY = 'userData';

/**
 * Provee estado de sesión (token, usuario, roles) y acciones de auth a la app.
 * @param {{ children: React.ReactNode }} props
 * @returns {React.ReactElement}
 */
export function AuthProvider({ children }) {
  const [token, setToken] = useState(null);
  const [user, setUser] = useState(null);
  const [bootstrapped, setBootstrapped] = useState(false);

  const isLoggedIn = !!token;
  const isAdmin = !!user?.isAdmin;

  /** Restaura token y usuario en caché desde storage al arrancar. */
  const loadFromStorage = useCallback(async () => {
    const [t, cached] = await Promise.all([
      storage.getItem('userToken'),
      storage.getItem(USER_CACHE_KEY),
    ]);
    setToken(t);
    if (cached) {
      try {
        setUser(JSON.parse(cached));
      } catch {
        // ignore
      }
    }
  }, []);

  /**
   * Actualiza el usuario en memoria y en localStorage.
   * @param {object|null} nextUser perfil o null para limpiar
   */
  const persistUser = useCallback(async (nextUser) => {
    setUser(nextUser);
    if (nextUser) {
      await storage.setItem(USER_CACHE_KEY, JSON.stringify(nextUser));
    } else {
      await storage.removeItem(USER_CACHE_KEY);
    }
  }, []);

  /**
   * Refresca el perfil desde `/users/me` si hay token.
   * @returns {Promise<object|null>}
   */
  const refreshUser = useCallback(async () => {
    if (!token) return null;
    const res = await api.get('/users/me');
    const nextUser = res.data;
    await persistUser(nextUser);
    return nextUser;
  }, [token, persistUser]);

  /**
   * Establece o borra el JWT de sesión y sincroniza storage.
   * @param {string|null} newToken token JWT o null para cerrar sesión
   */
  const setSessionToken = useCallback(async (newToken) => {
    if (newToken) {
      await storage.setItem('userToken', newToken);
      setToken(newToken);
    } else {
      await storage.removeItem('userToken');
      await storage.removeItem(USER_CACHE_KEY);
      setToken(null);
      setUser(null);
    }
  }, []);

  /** Cierra sesión (limpia token y usuario). */
  const logout = useCallback(async () => {
    await setSessionToken(null);
  }, [setSessionToken]);

  useEffect(() => {
    (async () => {
      try {
        await loadFromStorage();
      } finally {
        setBootstrapped(true);
      }
    })();
  }, [loadFromStorage]);

  const value = useMemo(
    () => ({
      bootstrapped,
      token,
      user,
      isLoggedIn,
      isAdmin,
      setSessionToken,
      persistUser,
      refreshUser,
      logout,
    }),
    [bootstrapped, token, user, isLoggedIn, isAdmin, setSessionToken, persistUser, refreshUser, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

/**
 * Hook de acceso al contexto de autenticación.
 * @returns {{
 *   bootstrapped: boolean,
 *   token: string|null,
 *   user: object|null,
 *   isLoggedIn: boolean,
 *   isAdmin: boolean,
 *   setSessionToken: (newToken: string|null) => Promise<void>,
 *   persistUser: (nextUser: object|null) => Promise<void>,
 *   refreshUser: () => Promise<object|null>,
 *   logout: () => Promise<void>
 * }}
 */
export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
