import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import i18n from 'i18next';
import authService from '../services/authService';
import api from '../services/api';
import { useToast } from '../context/ToastContext';
import { getErrorMessage } from '../utils/errorUtils';
import { getDiscordOAuthRedirectUri } from '../utils/discordOAuth';
import PageShell from '../components/PageShell';
import './AuthPage.css';

/**
 * Página de registro con usuario, credenciales, Riot ID y OAuth de Discord.
 * @returns {JSX.Element}
 */
export default function RegisterPage() {
  const toast = useToast();
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [username, setUsername] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [riotId, setRiotId] = useState('');
  const [loading, setLoading] = useState(false);
  const [discordLoading, setDiscordLoading] = useState(false);

  /**
   * Registra usuario con Riot ID y redirige al login tras éxito.
   * @param {React.FormEvent} e - Evento de envío del formulario de registro.
   * @returns {Promise<void>}
   */
  const handleRegister = async (e) => {
    e.preventDefault();
    if (!username || !email || !password || !riotId) {
      toast.show(t('auth.fillAllFields'), 'warning');
      return;
    }
    if (!riotId.includes('#')) {
      toast.show(t('auth.riotIdFormatNameTagLine'), 'warning');
      return;
    }
    const [riotGameName, riotTagLine] = riotId.split('#');
    setLoading(true);
    try {
      await authService.register({
        username,
        email,
        password,
        riotGameName: riotGameName.trim(),
        riotTagLine: riotTagLine.trim(),
      });
      toast.show(t('auth.registerSuccess'), 'success');
      setTimeout(() => navigate('/login'), 1500);
    } catch (error) {
      toast.show(getErrorMessage(error), 'error');
    } finally {
      setLoading(false);
    }
  };

  /**
   * Inicia registro/login vía Discord OAuth (redirección externa).
   * @returns {Promise<void>}
   */
  const handleDiscordRegister = async () => {
    setDiscordLoading(true);
    try {
      const { data } = await api.get('/auth/discord/url', {
        params: { platform: 'web', redirectUri: getDiscordOAuthRedirectUri() },
      });
      if (!data?.url) throw new Error(i18n.t('auth.discordOauthInitFailed'));
      window.location.assign(data.url);
    } catch (e) {
      toast.show(getErrorMessage(e), 'error');
      setDiscordLoading(false);
    }
  };

  return (
    <PageShell showHeader={false}>
      <div className="auth-page">
        <form className="auth-form glass-panel fade-in" onSubmit={handleRegister}>
          <h1 className="auth-form__title">{t('auth.registerTitle')}</h1>
          <p className="auth-form__subtitle">{t('auth.registerSubtitle')}</p>

          <label className="auth-field">
            <span>{t('auth.usernameLabel')}</span>
            <input value={username} onChange={(e) => setUsername(e.target.value)} placeholder={t('auth.usernamePlaceholder')} />
          </label>
          <label className="auth-field">
            <span>{t('auth.emailLabel')}</span>
            <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder={t('auth.emailPlaceholder')} />
          </label>
          <label className="auth-field">
            <span>{t('auth.passwordLabel')}</span>
            <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} placeholder={t('auth.passwordMinCharsPlaceholder')} />
          </label>
          <label className="auth-field">
            <span>RIOT ID *</span>
            <input value={riotId} onChange={(e) => setRiotId(e.target.value)} placeholder={t('auth.riotIdPlaceholder')} />
            <small className="auth-hint">{t('auth.riotIdHint')}</small>
          </label>

          <button type="submit" className="auth-submit gradient-cta" disabled={loading}>
            {loading ? '…' : t('auth.registerButton')}
          </button>
          <button type="button" className="auth-discord" onClick={handleDiscordRegister} disabled={discordLoading}>
            <img src="/assets/discord-logo.png" alt="" width={18} height={18} />
            {discordLoading ? '…' : t('auth.continueWithDiscord')}
          </button>
          <Link to="/login" className="auth-link">{t('auth.haveAccountLogin')}</Link>
          <Link to="/" className="auth-back">{t('common.back')}</Link>
        </form>
      </div>
    </PageShell>
  );
}
