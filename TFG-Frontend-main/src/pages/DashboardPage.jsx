import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import PageShell from '../components/PageShell';
import MatchCard from '../components/MatchCard';
import api from '../services/api';
import { useToast } from '../context/ToastContext';
import { getErrorMessage } from '../utils/errorUtils';
import { useAuth } from '../context/AuthContext';
import './DashboardPage.css';

const DISCORD_LOGO = '/assets/discord-logo.png';
const DDRAGON_FALLBACK = '14.24.1';

const RANK_COLORS = {
  IRON: '#8a7878',
  BRONZE: '#cd7f32',
  SILVER: '#a8a9ad',
  GOLD: '#c9ab5a',
  PLATINUM: '#00c0b4',
  EMERALD: '#50c878',
  DIAMOND: '#b9f2ff',
  MASTER: '#9b59b6',
  GRANDMASTER: '#e74c3c',
  CHALLENGER: '#f1c40f',
  UNRANKED: '#8f8f9e',
};

/**
 * Color hex del tier de ranked.
 * @param {string} [tier] - Tier de ranked (p. ej. GOLD, MASTER).
 * @returns {string} Color hexadecimal para la insignia.
 */
const getRankColor = (tier) => RANK_COLORS[tier?.toUpperCase()] || RANK_COLORS.UNRANKED;

/**
 * Bloque de estadística para SoloQ o métricas de plataforma en el dashboard.
 * @param {{ label: string, value: string|number, sub?: string, color?: string, delay?: number }} props
 * @returns {JSX.Element}
 */
function StatCard({ label, value, sub, color, delay = 0 }) {
  return (
    <div className="dash-stat fade-in" style={{ animationDelay: `${delay}ms` }}>
      <span className="dash-stat__label">{label}</span>
      <span className="dash-stat__value" style={{ color: color || '#fff' }}>
        {value}
      </span>
      {sub ? <span className="dash-stat__sub">{sub}</span> : null}
    </div>
  );
}

/**
 * Dashboard del usuario autenticado con perfil, enlaces y partidas recientes.
 * @returns {JSX.Element}
 */
export default function DashboardPage() {
  const toast = useToast();
  const { user, refreshUser } = useAuth();
  const { t, i18n } = useTranslation();
  const [userData, setUserData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [ddVersion, setDdVersion] = useState(DDRAGON_FALLBACK);
  const [globalPosition, setGlobalPosition] = useState(null);
  const [upcomingMatches, setUpcomingMatches] = useState([]);
  const [recentMatches, setRecentMatches] = useState([]);
  const [loadingMatches, setLoadingMatches] = useState(false);
  const [matchOffset, setMatchOffset] = useState(0);
  const [loadingMoreMatches, setLoadingMoreMatches] = useState(false);
  const [hasMoreMatches, setHasMoreMatches] = useState(true);
  const [discordModalVisible, setDiscordModalVisible] = useState(false);
  const [riotModalVisible, setRiotModalVisible] = useState(false);
  const [riotIdInput, setRiotIdInput] = useState('');
  const [linkingRiot, setLinkingRiot] = useState(false);
  const [riotRequiredIconId, setRiotRequiredIconId] = useState(null);
  const [riotRequiredIconUrl, setRiotRequiredIconUrl] = useState('');
  const [riotVerificationExpiresAt, setRiotVerificationExpiresAt] = useState(null);
  const [confirmingRiot, setConfirmingRiot] = useState(false);
  const [passwordModalVisible, setPasswordModalVisible] = useState(false);
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [currentPassword, setCurrentPassword] = useState('');
  const [savingPassword, setSavingPassword] = useState(false);

  useEffect(() => {
    fetch('https://ddragon.leagueoflegends.com/api/versions.json')
      .then((r) => r.json())
      .then((versions) => {
        if (versions?.[0]) setDdVersion(versions[0]);
      })
      .catch(() => {});
  }, []);

  /**
   * Carga partidas ranked recientes paginadas del usuario actual.
   * @param {number} [offset] - Desplazamiento en el historial de partidas ranked.
   * @param {object[]} [current] - Lista acumulada de partidas ya cargadas.
   * @returns {Promise<void>}
   */
  const fetchRecentMatches = async (offset = 0, current = []) => {
    if (offset === 0) setLoadingMatches(true);
    else setLoadingMoreMatches(true);
    try {
      const res = await api.get('/users/me/recent-matches', { params: { offset, count: 5 } });
      const newMatches = res.data || [];
      setRecentMatches([...current, ...newMatches]);
      setMatchOffset(offset + 5);
      if (newMatches.length < 5) setHasMoreMatches(false);
    } catch {
      if (offset === 0) setRecentMatches([]);
      setHasMoreMatches(false);
    } finally {
      setLoadingMatches(false);
      setLoadingMoreMatches(false);
    }
  };

  /** Carga perfil, posición en el ranking y próximas partidas de torneo. @returns {Promise<void>} */
  const fetchProfile = async () => {
    try {
      const profile = user || (await refreshUser());
      setUserData(profile);

      const [lbRes, upcomingRes] = await Promise.allSettled([
        api.get('/leaderboard'),
        api.get('/users/me/upcoming-matches'),
      ]);

      if (lbRes.status === 'fulfilled') {
        const lb = lbRes.value.data || [];
        const me = lb.find((p) => p.username === profile.username);
        if (me) setGlobalPosition(me.position);
      }
      if (upcomingRes.status === 'fulfilled') {
        setUpcomingMatches(upcomingRes.value.data || []);
      }
    } catch (error) {
      console.error('Error cargando perfil:', error);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchProfile();
    fetchRecentMatches(0, []);
  }, []);

  /** Abre el modal de instrucciones para vincular Discord. @returns {void} */
  const handleJoinDiscord = () => setDiscordModalVisible(true);

  /** Abre la invitación de Discord en una pestaña nueva y cierra el modal. @returns {void} */
  const openDiscordInvite = () => {
    window.open('https://discord.gg/G3XbE6jWz', '_blank', 'noopener,noreferrer');
    setDiscordModalVisible(false);
  };

  /** Reinicia el estado de vinculación Riot y abre el modal de enlace de cuenta. @returns {void} */
  const openPasswordModal = () => {
    setNewPassword('');
    setConfirmPassword('');
    setCurrentPassword('');
    setPasswordModalVisible(true);
  };

  /** Guarda contraseña local para login con email. @returns {Promise<void>} */
  const handleSavePassword = async () => {
    if (newPassword.length < 6) {
      toast.show(t('dashboard.password.minLength'), 'warning');
      return;
    }
    if (newPassword !== confirmPassword) {
      toast.show(t('dashboard.password.mismatch'), 'warning');
      return;
    }
    setSavingPassword(true);
    try {
      const body = {
        password: newPassword,
        confirmPassword,
      };
      if (userData?.canLoginWithPassword) {
        body.currentPassword = currentPassword;
      }
      await api.post('/users/me/password', body);
      toast.show(t('dashboard.password.saved'), 'success');
      setPasswordModalVisible(false);
      const profile = await refreshUser();
      setUserData(profile);
    } catch (e) {
      toast.show(getErrorMessage(e), 'error');
    } finally {
      setSavingPassword(false);
    }
  };

  const openRiotModal = () => {
    setRiotIdInput(userData?.riotSummonerName || '');
    setRiotRequiredIconId(null);
    setRiotRequiredIconUrl('');
    setRiotVerificationExpiresAt(null);
    setRiotModalVisible(true);
  };

  /** Inicia la verificación de cuenta Riot (reto de icono de perfil). @returns {Promise<void>} */
  const handleLinkRiot = async () => {
    const raw = (riotIdInput || '').trim();
    if (!raw) {
      toast.show(t('dashboard.riot.enterRiotId'), 'warning');
      return;
    }
    if (!raw.includes('#')) {
      toast.show(t('dashboard.riot.riotIdFormatNameTag'), 'warning');
      return;
    }
    const hashIdx = raw.indexOf('#');
    const gameName = raw.slice(0, hashIdx);
    const tagLine = raw.slice(hashIdx + 1);
    if (!gameName?.trim() || !tagLine?.trim()) {
      toast.show(t('dashboard.riot.riotIdFormatNameTag'), 'warning');
      return;
    }

    setLinkingRiot(true);
    try {
      const res = await api.post('/users/me/riot/link/start', null, {
        params: { gameName: gameName.trim(), tagLine: tagLine.trim() },
      });
      const requiredProfileIconId = res?.data?.requiredProfileIconId;
      const iconUrl = res?.data?.iconUrl;
      const expiresAt = res?.data?.expiresAt;
      if (requiredProfileIconId != null) {
        setRiotRequiredIconId(requiredProfileIconId);
        setRiotRequiredIconUrl(typeof iconUrl === 'string' ? iconUrl : '');
        setRiotVerificationExpiresAt(expiresAt ?? null);
        toast.show(t('dashboard.riot.challengeGenerated'), 'success');
      } else {
        toast.show(t('dashboard.riot.challengeGenerateFailed'), 'error');
      }
    } catch (e) {
      toast.show(getErrorMessage(e), 'error');
    } finally {
      setLinkingRiot(false);
    }
  };

  /** Confirma el enlace Riot tras cambiar el icono de perfil. @returns {Promise<void>} */
  const riotChallengeIconUrl =
    riotRequiredIconId != null
      ? `https://ddragon.leagueoflegends.com/cdn/${ddVersion}/img/profileicon/${riotRequiredIconId}.png`
      : riotRequiredIconUrl;

  const handleConfirmRiotLink = async () => {
    if (riotRequiredIconId == null) {
      toast.show(t('dashboard.riot.generateFirst'), 'warning');
      return;
    }
    setConfirmingRiot(true);
    try {
      await api.post('/users/me/riot/link/confirm');
      toast.show(t('dashboard.riot.linkedSuccessfully'), 'success');
      setRiotModalVisible(false);
      await fetchProfile();
      await fetchRecentMatches(0, []);
    } catch (e) {
      toast.show(getErrorMessage(e), 'error');
    } finally {
      setConfirmingRiot(false);
    }
  };

  if (loading) {
    return (
      <PageShell>
        <div className="dash-state dash-state--center">
          <span className="dash-spinner" aria-hidden />
          <p className="dash-state__text">{t('dashboard.loadingProfile')}</p>
        </div>
      </PageShell>
    );
  }

  if (!userData) {
    return (
      <PageShell>
        <div className="dash-state dash-state--center">
          <p className="dash-state__error">{t('dashboard.profileLoadFailed')}</p>
          <Link to="/login" className="dash-retry-btn">
            {t('dashboard.backToLogin')}
          </Link>
        </div>
      </PageShell>
    );
  }

  const rankColor = getRankColor(userData.rankTier);
  const isUnranked = !userData.rankTier || userData.rankTier === 'UNRANKED';
  const profileIconUrl =
    userData.profileIconId != null
      ? `https://ddragon.leagueoflegends.com/cdn/${ddVersion}/img/profileicon/${userData.profileIconId}.png`
      : null;

  const locale = i18n.language?.toLowerCase?.().startsWith('en') ? 'en-US' : 'es-ES';

  return (
    <PageShell>
      {discordModalVisible && (
        <div
          className="dash-modal-overlay"
          role="dialog"
          aria-modal="true"
          aria-labelledby="discord-modal-title"
          onClick={() => setDiscordModalVisible(false)}
          onKeyDown={(e) => e.key === 'Escape' && setDiscordModalVisible(false)}
        >
          <div className="dash-modal dash-modal--discord" onClick={(e) => e.stopPropagation()}>
            <header className="dash-modal__header">
              <div className="dash-modal__icon-wrap dash-modal__icon-wrap--discord">
                <img src={DISCORD_LOGO} alt="" className="dash-modal__logo" />
              </div>
              <div>
                <h2 id="discord-modal-title" className="dash-modal__title">
                  {t('dashboard.discord.title')}
                </h2>
                <p className="dash-modal__sub">{t('dashboard.discord.subtitle')}</p>
              </div>
            </header>

            <ol className="dash-discord-steps">
              {[
                { n: '1', text: t('dashboard.discord.step1') },
                { n: '2', text: t('dashboard.discord.step2') },
                { n: '3', text: t('dashboard.discord.step3') },
              ].map((step, i) => (
                <li key={i} className="dash-discord-step">
                  <span className="dash-discord-step__num">{step.n}</span>
                  <p className="dash-discord-step__text">{step.text}</p>
                </li>
              ))}
            </ol>

            <button type="button" className="dash-btn dash-btn--discord" onClick={openDiscordInvite}>
              {t('dashboard.discord.joinServerArrow')}
            </button>
            <button
              type="button"
              className="dash-btn dash-btn--ghost"
              onClick={() => setDiscordModalVisible(false)}
            >
              {t('common.close')}
            </button>
          </div>
        </div>
      )}

      {passwordModalVisible && (
        <div
          className="dash-modal-overlay"
          role="dialog"
          aria-modal="true"
          aria-labelledby="password-modal-title"
          onClick={() => setPasswordModalVisible(false)}
          onKeyDown={(e) => e.key === 'Escape' && setPasswordModalVisible(false)}
        >
          <div className="dash-modal dash-modal--password" onClick={(e) => e.stopPropagation()}>
            <h2 id="password-modal-title" className="dash-modal__title">
              {userData?.canLoginWithPassword
                ? t('dashboard.password.changeTitle')
                : t('dashboard.password.createTitle')}
            </h2>
            <p className="dash-modal__sub">
              {userData?.canLoginWithPassword
                ? t('dashboard.password.changeSub')
                : t('dashboard.password.createSub')}
            </p>

            {userData?.canLoginWithPassword && (
              <input
                type="password"
                className="dash-riot-input glass-panel"
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
                placeholder={t('dashboard.password.currentPassword')}
                autoComplete="current-password"
              />
            )}

            <input
              type="password"
              className="dash-riot-input glass-panel"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              placeholder={t('dashboard.password.newPassword')}
              autoComplete="new-password"
            />

            <input
              type="password"
              className="dash-riot-input glass-panel"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              placeholder={t('dashboard.password.confirmPassword')}
              autoComplete="new-password"
            />

            <button
              type="button"
              className="dash-btn gradient-cta"
              onClick={handleSavePassword}
              disabled={savingPassword}
            >
              {savingPassword ? (
                <span className="dash-spinner dash-spinner--sm" />
              ) : (
                t('common.confirm')
              )}
            </button>

            <button
              type="button"
              className="dash-btn dash-btn--ghost"
              onClick={() => setPasswordModalVisible(false)}
            >
              {t('common.cancel')}
            </button>
          </div>
        </div>
      )}

      {riotModalVisible && (
        <div
          className="dash-modal-overlay"
          role="dialog"
          aria-modal="true"
          aria-labelledby="riot-modal-title"
          onClick={() => setRiotModalVisible(false)}
          onKeyDown={(e) => e.key === 'Escape' && setRiotModalVisible(false)}
        >
          <div className="dash-modal dash-modal--riot" onClick={(e) => e.stopPropagation()}>
            <h2 id="riot-modal-title" className="dash-modal__title">
              {t('dashboard.riot.title')}
            </h2>
            <p className="dash-modal__sub">{t('dashboard.riot.subtitle')}</p>

            <input
              type="text"
              className="dash-riot-input glass-panel"
              value={riotIdInput}
              onChange={(e) => setRiotIdInput(e.target.value)}
              placeholder={t('auth.riotIdPlaceholder')}
              autoCapitalize="none"
              autoComplete="off"
            />

            {riotRequiredIconId != null && (
              <div className="dash-riot-verify">
                <p className="dash-modal__sub">{t('dashboard.riot.step1')}</p>
                <div className="dash-riot-verify__row">
                  {riotChallengeIconUrl && (
                    <img
                      src={riotChallengeIconUrl}
                      alt=""
                      className="dash-riot-icon-preview"
                      onError={(e) => {
                        if (riotRequiredIconUrl && e.currentTarget.src !== riotRequiredIconUrl) {
                          e.currentTarget.src = riotRequiredIconUrl;
                        }
                      }}
                    />
                  )}
                  <code className="dash-discord-cmd">Icono ID: {riotRequiredIconId}</code>
                </div>
                <p className="dash-modal__sub dash-riot-verify__hint">
                  {t('dashboard.riot.step2Prefix')}{' '}
                  <strong>{t('common.confirm')}</strong> {t('dashboard.riot.step2Suffix')}
                </p>
                {riotVerificationExpiresAt && (
                  <p className="dash-modal__sub dash-riot-verify__expires">
                    {t('dashboard.riot.expires', {
                      date: new Date(riotVerificationExpiresAt * 1000).toLocaleString(locale),
                    })}
                  </p>
                )}
              </div>
            )}

            <button
              type="button"
              className="dash-btn gradient-cta"
              onClick={handleLinkRiot}
              disabled={linkingRiot}
            >
              {linkingRiot ? <span className="dash-spinner dash-spinner--sm" /> : t('dashboard.riot.linkButton')}
            </button>

            <button
              type="button"
              className="dash-btn dash-btn--confirm"
              onClick={handleConfirmRiotLink}
              disabled={confirmingRiot || riotRequiredIconId == null}
            >
              {confirmingRiot ? <span className="dash-spinner dash-spinner--sm" /> : t('common.confirm')}
            </button>

            <button
              type="button"
              className="dash-btn dash-btn--ghost"
              onClick={() => setRiotModalVisible(false)}
            >
              {t('common.cancel')}
            </button>
          </div>
        </div>
      )}

      <div className="page-content dash-page fade-in">
        <section
          className="dash-profile glass-panel"
          style={{ '--rank-color': rankColor }}
        >
          <div className="dash-profile__top">
            <div className="dash-avatar" style={{ borderColor: rankColor }}>
              {profileIconUrl ? (
                <img src={profileIconUrl} alt="" className="dash-avatar__img" />
              ) : (
                <span className="dash-avatar__letter">
                  {userData.username?.[0]?.toUpperCase()}
                </span>
              )}
            </div>
            <div className="dash-profile__info">
              <h1 className="dash-profile__name">
                {userData.riotSummonerName || userData.username}
              </h1>
              <p className="dash-profile__user">{userData.username}</p>
              <span className="dash-rank-pill" style={{ borderColor: rankColor, color: rankColor }}>
                {isUnranked
                  ? t('dashboard.unrankedUpper')
                  : `${userData.rankTier} ${userData.rankDivision}`}
                {!isUnranked && (
                  <span className="dash-rank-pill__lp">
                    {' · '}
                    {userData.leaguePoints} LP
                  </span>
                )}
              </span>
            </div>
          </div>

          <div className="dash-riot-link">
            <p className="dash-riot-link__text">
              {userData?.riotSummonerName
                ? t('dashboard.riot.linkedLabel', { riotId: userData.riotSummonerName })
                : t('dashboard.riot.notLinkedLabel')}
            </p>
            <button type="button" className="dash-riot-link__btn" onClick={openRiotModal}>
              {userData?.riotSummonerName ? t('dashboard.change') : t('dashboard.link')}
            </button>
          </div>
        </section>

        <h2 className="dash-section-title">{t('dashboard.soloqStats')}</h2>
        <div className="dash-stats">
          <StatCard
            label={t('dashboard.winsUpper')}
            value={userData.soloWins ?? 0}
            sub="SoloQ"
            color="#4ade80"
            delay={0}
          />
          <StatCard
            label={t('dashboard.lossesUpper')}
            value={userData.soloLosses ?? 0}
            sub="SoloQ"
            color="#f87171"
            delay={100}
          />
          <StatCard
            label={t('dashboard.winrateUpper')}
            value={userData.winRate ?? '0%'}
            sub={t('dashboard.gamesCount', {
              count: (userData.soloWins ?? 0) + (userData.soloLosses ?? 0),
            })}
            color="#60a5fa"
            delay={200}
          />
        </div>

        <h2 className="dash-section-title">{t('dashboard.internalRanking')}</h2>
        <section className="dash-elo glass-panel fade-in">
          <div className="dash-elo__body">
            <span className="dash-elo__label">{t('dashboard.globalPosition')}</span>
            <span className="dash-elo__position">
              {globalPosition != null ? `#${globalPosition}` : t('dashboard.dash')}
            </span>
            <span className="dash-elo__sub">
              {globalPosition != null ? t('dashboard.inRanking') : t('dashboard.noRiotAccount')}
            </span>
          </div>
        </section>

        <section
          className={`dash-discord glass-panel fade-in ${userData?.discordId ? 'dash-discord--linked' : ''}`}
        >
          <div
            className="dash-discord__icon"
            style={{
              backgroundColor: userData?.discordId
                ? 'rgba(34,197,94,0.15)'
                : 'rgba(88,101,242,0.2)',
              borderColor: userData?.discordId
                ? 'rgba(34,197,94,0.4)'
                : 'rgba(88,101,242,0.5)',
            }}
          >
            {userData?.discordId ? (
              <span className="dash-discord__check">✓</span>
            ) : (
              <img src={DISCORD_LOGO} alt="" className="dash-discord__logo" />
            )}
          </div>
          <div className="dash-discord__text">
            <p
              className="dash-discord__title"
              style={{ color: userData?.discordId ? '#4ade80' : '#7289da' }}
            >
              {userData?.discordId ? t('dashboard.discord.linked') : t('dashboard.discord.connect')}
            </p>
            <p className="dash-discord__sub">
              {userData?.discordId
                ? t('dashboard.discord.linkedSub')
                : t('dashboard.discord.connectSub')}
            </p>
          </div>
          {userData?.discordId ? (
            <div className="dash-discord__actions">
              <span className="dash-discord__badge">{t('dashboard.activeUpper')}</span>
              <button
                type="button"
                className="dash-btn dash-btn--discord dash-btn--compact"
                onClick={openDiscordInvite}
              >
                {t('dashboard.discord.joinServerArrow')}
              </button>
            </div>
          ) : (
            <button
              type="button"
              className="dash-btn dash-btn--discord dash-btn--compact"
              onClick={handleJoinDiscord}
            >
              {t('dashboard.discord.connectButton')}
            </button>
          )}
        </section>

        <section
          className={`dash-password glass-panel fade-in ${userData?.canLoginWithPassword ? 'dash-password--active' : ''}`}
        >
          <div
            className="dash-password__icon"
            style={{
              backgroundColor: userData?.canLoginWithPassword
                ? 'rgba(34,197,94,0.15)'
                : 'rgba(251,191,36,0.12)',
              borderColor: userData?.canLoginWithPassword
                ? 'rgba(34,197,94,0.4)'
                : 'rgba(251,191,36,0.35)',
            }}
          >
            <span className="dash-password__glyph">{userData?.canLoginWithPassword ? '✓' : '🔑'}</span>
          </div>
          <div className="dash-password__text">
            <p
              className="dash-password__title"
              style={{ color: userData?.canLoginWithPassword ? '#4ade80' : '#fbbf24' }}
            >
              {userData?.canLoginWithPassword
                ? t('dashboard.password.active')
                : t('dashboard.password.title')}
            </p>
            <p className="dash-password__sub">
              {userData?.canLoginWithPassword
                ? t('dashboard.password.activeSub')
                : t('dashboard.password.createSub')}
            </p>
          </div>
          <button
            type="button"
            className="dash-btn dash-btn--compact dash-btn--password"
            onClick={openPasswordModal}
          >
            {userData?.canLoginWithPassword
              ? t('dashboard.password.changeButton')
              : t('dashboard.password.createButton')}
          </button>
        </section>

        <h2 className="dash-section-title">{t('dashboard.competition')}</h2>
        <div className="dash-actions">
          <Link to="/tournaments" className="dash-action dash-action--red">
            <span className="dash-action__title">{t('nav.tournaments')}</span>
            <span className="dash-action__sub">{t('dashboard.exploreAndJoin')}</span>
          </Link>
          <Link to="/my-team" className="dash-action dash-action--dark">
            <span className="dash-action__title">{t('dashboard.myTeam')}</span>
            <span className="dash-action__sub">{t('dashboard.manageTeam')}</span>
          </Link>
        </div>

        {upcomingMatches.length > 0 && (
          <>
            <h2 className="dash-section-title">{t('dashboard.upcomingMatches')}</h2>
            {upcomingMatches.map((m) => (
              <article key={m.matchId} className="dash-upcoming glass-panel fade-in">
                <div className="dash-upcoming__header">
                  <span className="dash-upcoming__tournament">{m.tournamentName}</span>
                  <span className="dash-upcoming__round">
                    {t('dashboard.roundN', { n: m.round })}
                  </span>
                </div>
                <div className="dash-upcoming__teams">
                  <span>{m.teamAName}</span>
                  <span className="dash-upcoming__vs">{t('dashboard.vs')}</span>
                  <span>{m.teamBName}</span>
                </div>
                <Link
                  to={`/bracket/${m.tournamentId}`}
                  className="dash-upcoming__link"
                >
                  {t('dashboard.viewBracket')}
                </Link>
              </article>
            ))}
          </>
        )}

        <div className="dash-section-header">
          <h2 className="dash-section-title">{t('dashboard.recentMatches')}</h2>
          <Link to="/players" className="dash-section-link">
            {t('dashboard.searchPlayer')}
          </Link>
        </div>

        {loadingMatches ? (
          <div className="dash-matches-loading">
            <span className="dash-spinner dash-spinner--sm" />
            <span>{t('dashboard.loadingMatches')}</span>
          </div>
        ) : recentMatches.length === 0 ? (
          <p className="dash-matches-empty glass-panel">
            {userData?.riotSummonerName
              ? t('dashboard.noRecentRanked')
              : t('dashboard.syncRiotToSeeMatches')}
          </p>
        ) : (
          <div className="dash-matches">
            {recentMatches.map((m, i) => (
              <MatchCard key={m.matchId || i} match={m} version={ddVersion} />
            ))}
            {hasMoreMatches && (
              <button
                type="button"
                className="dash-load-more"
                onClick={() => fetchRecentMatches(matchOffset, recentMatches)}
                disabled={loadingMoreMatches}
              >
                {loadingMoreMatches ? (
                  <span className="dash-spinner dash-spinner--sm" />
                ) : (
                  t('playerProfile.loadMore5')
                )}
              </button>
            )}
          </div>
        )}
      </div>
    </PageShell>
  );
}
