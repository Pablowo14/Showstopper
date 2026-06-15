import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import i18n from 'i18next';
import authService from '../services/authService';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { getErrorMessage } from '../utils/errorUtils';
import { getDiscordOAuthRedirectUri } from '../utils/discordOAuth';
import PageShell from '../components/PageShell';
import './AuthPage.css';

/**
 * Página de inicio de sesión con email/contraseña y OAuth de Discord.
 * El callback OAuth se gestiona en {@link DiscordOAuthCallbackHandler}.
 * @returns {JSX.Element}
 */
export default function LoginPage() {
  const toast = useToast();
  const { setSessionToken, refreshUser } = useAuth();
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [discordLoading, setDiscordLoading] = useState(false);

  /**
   * Envía credenciales al backend y redirige a dashboard o admin.
   * @param {React.FormEvent} e - Evento de envío del formulario de login.
   * @returns {Promise<void>}
   */
  const handleLogin = async (e) => {
    e.preventDefault();
    if (!email || !password) {
      toast.show(t('auth.fillAllFields'), 'warning');
      return;
    }
    setLoading(true);
    try {
      const res = await authService.login(email, password);
      if (res?.token) await setSessionToken(res.token);
      const profile = await refreshUser().catch(() => null);
      navigate(profile?.isAdmin ? '/admin' : '/dashboard', { replace: true });
    } catch (error) {
      toast.show(getErrorMessage(error), 'error');
    } finally {
      setLoading(false);
    }
  };

  /**
   * Obtiene la URL de OAuth Discord y redirige el navegador.
   * @returns {Promise<void>}
   */
  const handleDiscordLogin = async () => {
    setDiscordLoading(true);
    try {
      const { data } = await api.get('/auth/discord/url', {
        params: { platform: 'web', redirectUri: getDiscordOAuthRedirectUri() },
      });
      const authUrl = data?.url;
      if (!authUrl) throw new Error(i18n.t('auth.discordOauthInitFailed'));
      window.location.assign(authUrl);
    } catch (e) {
      toast.show(getErrorMessage(e), 'error');
      setDiscordLoading(false);
    }
  };

  return (
    <PageShell showHeader={false}>
      <div className="auth-page">
        <form className="auth-form glass-panel fade-in" onSubmit={handleLogin}>
          <h1 className="auth-form__title">{t('auth.welcomeTitle')}</h1>
          <p className="auth-form__subtitle">{t('auth.loginSubtitle')}</p>

          <label className="auth-field">
            <span>{t('auth.emailLabel')}</span>
            <input
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder={t('auth.emailPlaceholder')}
              autoComplete="email"
            />
          </label>

          <label className="auth-field">
            <span>{t('auth.passwordLabel')}</span>
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder={t('auth.passwordPlaceholder')}
              autoComplete="current-password"
            />
          </label>

          <button type="submit" className="auth-submit gradient-cta" disabled={loading}>
            {loading ? '…' : t('auth.enter')}
          </button>

          <button
            type="button"
            className="auth-discord"
            onClick={handleDiscordLogin}
            disabled={discordLoading || loading}
          >
            <img src="/assets/discord-logo.png" alt="" width={18} height={18} />
            {discordLoading ? '…' : t('auth.continueWithDiscord')}
          </button>

          <Link to="/register" className="auth-link">
            {t('auth.noAccountRegister')}
          </Link>
          <Link to="/" className="auth-back">
            {t('common.back')}
          </Link>
        </form>
      </div>
    </PageShell>
  );
}
