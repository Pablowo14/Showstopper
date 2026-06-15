import React, { useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { getErrorMessage } from '../utils/errorUtils';

/**
 * Completa el flujo OAuth de Discord cuando la URL trae {@code ?code=} y {@code state=}
 * (redirect en la raíz del origen, válido desde cualquier ruta de la app).
 * @param {{ children: React.ReactNode }} props
 * @returns {React.ReactElement}
 */
export default function DiscordOAuthCallbackHandler({ children }) {
  const navigate = useNavigate();
  const { setSessionToken, refreshUser } = useAuth();
  const toast = useToast();
  const processingRef = useRef(false);

  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    const code = params.get('code');
    const state = params.get('state');
    if (!code || !state || processingRef.current) return;

    processingRef.current = true;

    (async () => {
      try {
        const tokenRes = await api.get('/auth/discord/callback', { params: { code, state } });
        const token = tokenRes.data?.token;
        if (token) await setSessionToken(token);
        const pathOnly = window.location.pathname || '/';
        window.history.replaceState({}, document.title, pathOnly);
        const profile = await refreshUser().catch(() => null);
        navigate(profile?.isAdmin ? '/admin' : '/dashboard', { replace: true });
      } catch (e) {
        const pathOnly = window.location.pathname || '/';
        window.history.replaceState({}, document.title, pathOnly);
        toast.show(getErrorMessage(e), 'error');
        processingRef.current = false;
      }
    })();
  }, [navigate, refreshUser, setSessionToken, toast]);

  return children;
}
