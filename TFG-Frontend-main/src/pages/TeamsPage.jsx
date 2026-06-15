import React, { useState, useEffect, useCallback } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import PageShell from '../components/PageShell';
import api from '../services/api';
import { useToast } from '../context/ToastContext';
import { getErrorMessage, getBackendErrorKeyFromError } from '../utils/errorUtils';
import { useAuth } from '../context/AuthContext';
import './TeamsPage.css';

const POSITIONS = ['TOP', 'JUNGLE', 'MID', 'ADC', 'SUPPORT'];

const POSITION_COLORS = {
  TOP: '#e74c3c',
  JUNGLE: '#27ae60',
  MID: '#3498db',
  ADC: '#f39c12',
  SUPPORT: '#9b59b6',
};

/**
 * Contenedor modal accesible para flujos de crear/unirse/buscar equipo.
 * @param {{ open: boolean, onClose: () => void, title?: string, children: React.ReactNode }} props
 * @returns {JSX.Element|null}
 */
function Modal({ open, onClose, title, children }) {
  useEffect(() => {
    if (!open) return undefined;
    const onEsc = (e) => {
      if (e.key === 'Escape') onClose();
    };
    document.addEventListener('keydown', onEsc);
    return () => document.removeEventListener('keydown', onEsc);
  }, [open, onClose]);

  if (!open) return null;

  return (
    <div className="teams-modal-overlay" role="presentation" onClick={onClose}>
      <div
        className="teams-modal fade-in"
        role="dialog"
        aria-modal="true"
        aria-labelledby={title ? 'teams-modal-title' : undefined}
        onClick={(e) => e.stopPropagation()}
      >
        {title ? (
          <h2 id="teams-modal-title" className="teams-modal__title">
            {title}
          </h2>
        ) : null}
        {children}
      </div>
    </div>
  );
}

/**
 * Fila de botones de posición en la línea (TOP, JUNGLE, etc.).
 * @param {{ value: string|null, onChange: (pos: string) => void, disabled?: boolean }} props
 * @returns {JSX.Element}
 */
function PositionPicker({ value, onChange, disabled }) {
  return (
    <div className="teams-pos-row" style={{ marginBottom: 20 }}>
      {POSITIONS.map((pos) => {
        const active = value === pos;
        const color = POSITION_COLORS[pos];
        return (
          <button
            key={pos}
            type="button"
            className={`teams-pos-btn${active ? ' teams-pos-btn--active' : ''}`}
            style={
              active
                ? { borderColor: color, backgroundColor: `${color}22`, color }
                : undefined
            }
            disabled={disabled}
            onClick={() => onChange(pos)}
          >
            {pos}
          </button>
        );
      })}
    </div>
  );
}

/**
 * Vista para usuarios sin equipo: crear, unirse o explorar equipos abiertos.
 * @param {{ onCreateTeam: () => void, onJoinTeam: () => void, openTeams: object[], loadingOpenTeams: boolean, onSelectTeam: (team: object) => void, onRefreshOpenTeams: () => void, showOpenTeams: boolean }} props
 * @returns {JSX.Element}
 */
function NoTeamView({
  onCreateTeam,
  onJoinTeam,
  openTeams,
  loadingOpenTeams,
  onSelectTeam,
  onRefreshOpenTeams,
  showOpenTeams,
}) {
  const { t } = useTranslation();

  return (
    <section className="teams-no-team fade-in">
      <h2 className="teams-no-team__title">{t('teams.noTeamTitle')}</h2>
      <p className="teams-no-team__sub">{t('teams.noTeamSubtitle')}</p>

      <button type="button" className="teams-btn-create gradient-cta" onClick={onCreateTeam}>
        {t('teams.createTeamButton')}
      </button>

      <button type="button" className="teams-btn-outline" onClick={onJoinTeam}>
        {t('teams.joinExistingTeam')}
      </button>

      {showOpenTeams && (
        <div className="teams-open-section">
          <div className="teams-open-header">
            <h3 className="teams-open-title">{t('teams.openTeamsTitle')}</h3>
            <button type="button" className="teams-open-refresh" onClick={onRefreshOpenTeams}>
              {loadingOpenTeams ? '...' : t('teams.refresh')}
            </button>
          </div>

          {loadingOpenTeams ? (
            <div className="teams-centered" style={{ padding: '10px 0' }}>
              <span className="teams-spinner teams-spinner--sm" aria-hidden />
            </div>
          ) : (openTeams || []).length === 0 ? (
            <p className="teams-open-empty">{t('teams.noOpenTeamsNow')}</p>
          ) : (
            <div className="teams-open-list">
              {(openTeams || []).slice(0, 8).map((team) => (
                <button key={team.id} type="button" className="teams-row" onClick={() => onSelectTeam(team)}>
                  <span className="teams-row-badge">{team.tag}</span>
                  <span className="teams-row__info">
                    <p className="teams-row__name">{team.name}</p>
                    <p className="teams-row__meta">
                      {t('teams.openTeamMeta', {
                        count: team.memberCount ?? 0,
                        captain: team.captainUsername ?? '—',
                      })}
                    </p>
                  </span>
                  <span className="teams-row__cta">{t('teams.enlistArrow')}</span>
                </button>
              ))}
            </div>
          )}
        </div>
      )}
    </section>
  );
}

/**
 * Vista del equipo actual del usuario con plantilla y acciones de capitán.
 * @param {{ team: object, me: object|null, submitting: boolean, onLeave: () => void, onKick: (teamId: number, userId: number) => void, onUpdateMyPosition: (pos: string) => void, onOpenTournaments: () => void, onGoTournaments: () => void }} props
 * @returns {JSX.Element}
 */
function MyTeamView({ team, me, submitting, onLeave, onKick, onUpdateMyPosition, onOpenTournaments, onGoTournaments }) {
  const { t } = useTranslation();
  const isCaptain =
    team?.captain?.id && me?.id && String(team.captain.id) === String(me.id);

  return (
    <section className="teams-my fade-in">
      <article className="teams-card glass-panel">
        <div className="teams-card__top">
          <span className="teams-tag-badge">{team.tag}</span>
          <div className="teams-card__info">
            <h2 className="teams-card__name">{team.name}</h2>
            <p className="teams-card__captain">
              {t('teams.captainLabel', { name: team.captain?.username || '—' })}
            </p>
          </div>
          <button type="button" className="teams-leave-btn" onClick={onLeave} disabled={submitting}>
            {t('common.logout')}
          </button>
        </div>
      </article>

      {isCaptain && (
        <>
          <h3 className="teams-members-title">{t('teams.captainManagement')}</h3>
          <div className="teams-captain-row">
            <button
              type="button"
              className="teams-captain-btn"
              onClick={onOpenTournaments}
              disabled={submitting}
            >
              {t('teams.signupTournamentTitle')}
            </button>
            <button
              type="button"
              className="teams-captain-btn teams-captain-btn--secondary"
              onClick={onGoTournaments}
              disabled={submitting}
            >
              {t('teams.seeTournaments')}
            </button>
          </div>
        </>
      )}

      {!!me && (
        <>
          <label className="teams-field-label">{t('teams.myPositionLabel')}</label>
          <PositionPicker value={null} onChange={onUpdateMyPosition} disabled={submitting} />
        </>
      )}

      <h3 className="teams-members-title">
        {t('teams.membersTitle', { count: team.members?.length || 0 })}
      </h3>
      {team.members?.length === 0 ? (
        <p className="teams-no-members">{t('teams.noMembersYet')}</p>
      ) : (
        (team.members || []).map((m, i) => {
          const pc = POSITION_COLORS[m.position] || '#888';
          const memberIsCaptain = team.captain?.id && m.user?.id === team.captain.id;
          const canKick =
            me?.id && team.captain?.id === me.id && m.user?.id && m.user.id !== me.id;
          return (
            <div
              key={m.id || i}
              className="teams-member-row fade-in"
              style={{ animationDelay: `${200 + i * 60}ms` }}
            >
              <span
                className="teams-position-badge"
                style={{ borderColor: pc, backgroundColor: `${pc}1a`, color: pc }}
              >
                {m.position}
              </span>
              <p className="teams-member-name">
                {(m.user?.riotSummonerName || m.user?.username) || `Jugador #${m.id}`}
                {memberIsCaptain ? ' (CAP)' : ''}
              </p>
              {canKick && (
                <button
                  type="button"
                  className="teams-kick-btn"
                  onClick={() => onKick(team.id, m.user.id)}
                  disabled={submitting}
                >
                  {t('teams.kickUpper')}
                </button>
              )}
            </div>
          );
        })
      )}
    </section>
  );
}

/**
 * Página de gestión de equipos: crear, unirse, plantilla e inscripción en torneos.
 * @param {{ initialView?: string|null, myTeamOnly?: boolean }} props
 * @returns {JSX.Element}
 */
export default function TeamsPage({ initialView = null, myTeamOnly = false }) {
  const toast = useToast();
  const { user, refreshUser } = useAuth();
  const { t } = useTranslation();
  const navigate = useNavigate();
  const location = useLocation();

  const [myTeam, setMyTeam] = useState(null);
  const [loading, setLoading] = useState(true);
  const [isAdmin, setIsAdmin] = useState(false);
  const [me, setMe] = useState(null);
  const [createModal, setCreateModal] = useState(false);
  const [joinModal, setJoinModal] = useState(false);
  const [searchModal, setSearchModal] = useState(false);
  const [openTeams, setOpenTeams] = useState([]);
  const [loadingOpenTeams, setLoadingOpenTeams] = useState(false);
  const [tournamentsModal, setTournamentsModal] = useState(false);
  const [openTournaments, setOpenTournaments] = useState([]);
  const [loadingTournaments, setLoadingTournaments] = useState(false);

  const [teamName, setTeamName] = useState('');
  const [teamTag, setTeamTag] = useState('');
  const [createPosition, setCreatePosition] = useState('MID');

  const [joinTeamId, setJoinTeamId] = useState('');
  const [joinTeamPreview, setJoinTeamPreview] = useState(null);
  const [joinPosition, setJoinPosition] = useState('MID');

  const [teamQuery, setTeamQuery] = useState('');
  const [teamResults, setTeamResults] = useState([]);
  const [searching, setSearching] = useState(false);

  const [submitting, setSubmitting] = useState(false);

  /** Carga perfil del usuario y su equipo (o atajo de admin). @returns {Promise<{ isAdmin?: boolean, team: object|null }>} */
  const fetchMyTeam = useCallback(async () => {
    try {
      const profile = user || (await refreshUser());
      setMe(profile);
      if (profile?.isAdmin) {
        setIsAdmin(true);
        setLoading(false);
        return { isAdmin: true, team: null };
      }
      const res = await api.get('/teams/me');
      setMyTeam(res.data);
      return { isAdmin: false, team: res.data || null };
    } catch (e) {
      if (e.response?.status === 404) setMyTeam(null);
      return { isAdmin: false, team: null };
    } finally {
      setLoading(false);
    }
  }, [user, refreshUser]);

  /** Obtiene equipos con menos de cinco miembros para unirse rápido. @returns {Promise<void>} */
  const fetchOpenTeams = useCallback(async () => {
    setLoadingOpenTeams(true);
    try {
      const res = await api.get('/teams', { params: { page: 0, size: 50 } });
      const items = res.data?.content || [];
      const open = items.filter((tm) => (tm.memberCount ?? 0) < 5);
      setOpenTeams(open);
    } catch {
      setOpenTeams([]);
    } finally {
      setLoadingOpenTeams(false);
    }
  }, []);

  /** Carga torneos en estado OPEN para inscripción del capitán. @returns {Promise<void>} */
  const fetchOpenTournaments = useCallback(async () => {
    setLoadingTournaments(true);
    try {
      const res = await api.get('/tournaments');
      const items = res.data || [];
      setOpenTournaments(items.filter((tr) => tr.status === 'OPEN'));
    } catch {
      setOpenTournaments([]);
    } finally {
      setLoadingTournaments(false);
    }
  }, []);

  useEffect(() => {
    let cancelled = false;

    (async () => {
      if (initialView === 'MY_TEAM') setLoading(true);

      const result = await fetchMyTeam();
      if (cancelled) return;

      if (!myTeamOnly && !result?.isAdmin && !result?.team) {
        fetchOpenTeams();
      }
    })();

    return () => {
      cancelled = true;
    };
  }, [location.key, fetchMyTeam, fetchOpenTeams, initialView, myTeamOnly]);

  useEffect(() => {
    if (loading) return;
    if (isAdmin) return;
    if (myTeam) return;
    if (myTeamOnly) return;
    fetchOpenTeams();
  }, [loading, isAdmin, myTeam, fetchOpenTeams, myTeamOnly]);

  /** Crea un equipo nuevo con el usuario actual como capitán. @returns {Promise<void>} */
  const handleCreateTeam = async () => {
    if (!teamName.trim() || !teamTag.trim()) {
      toast.show(t('teams.fillNameAndTag'), 'warning');
      return;
    }
    setSubmitting(true);
    try {
      await api.post('/teams', {
        name: teamName.trim(),
        tag: teamTag.trim().toUpperCase(),
        position: createPosition,
      });
      setCreateModal(false);
      setTeamName('');
      setTeamTag('');
      setCreatePosition('MID');
      toast.show(t('teams.teamCreated'), 'success');
      await fetchMyTeam();
    } catch (e) {
      toast.show(getErrorMessage(e), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  /** Se une a un equipo existente por ID y posición en la línea. @returns {Promise<void>} */
  const handleJoinTeam = async () => {
    if (!joinTeamId.trim()) {
      toast.show(t('teams.enterTeamId'), 'warning');
      return;
    }
    setSubmitting(true);
    try {
      await api.post('/teams/join', { teamId: parseInt(joinTeamId, 10), position: joinPosition });
      closeJoinModal();
      toast.show(t('teams.joinedTeam'), 'success');
      await fetchMyTeam();
    } catch (e) {
      toast.show(getErrorMessage(e), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  /** Busca equipos por texto en el modal de unirse. @returns {Promise<void>} */
  const searchTeams = async () => {
    setSearching(true);
    try {
      const res = await api.get('/teams', { params: { q: teamQuery, page: 0, size: 20 } });
      setTeamResults(res.data?.content || []);
    } catch (e) {
      toast.show(getErrorMessage(e), 'error');
    } finally {
      setSearching(false);
    }
  };

  /** Abre el modal de búsqueda y carga la lista inicial de equipos. @returns {Promise<void>} */
  const openSearch = async () => {
    setSearchModal(true);
    setTeamQuery('');
    setTeamResults([]);
    setSearching(true);
    try {
      const res = await api.get('/teams', { params: { page: 0, size: 20 } });
      setTeamResults(res.data?.content || []);
    } catch (e) {
      toast.show(getErrorMessage(e), 'error');
    } finally {
      setSearching(false);
    }
  };

  /**
   * Precarga el modal de unirse con el ID del equipo seleccionado.
   * @param {object} team
   * @returns {void}
   */
  const handleSelectTeamToJoin = (team) => {
    setJoinTeamId(String(team.id));
    setJoinTeamPreview({
      name: team.name,
      tag: team.tag,
      captainUsername: team.captainUsername,
      memberCount: team.memberCount,
    });
    setSearchModal(false);
    setJoinModal(true);
  };

  const closeJoinModal = () => {
    setJoinModal(false);
    setJoinTeamId('');
    setJoinTeamPreview(null);
  };

  /** Elimina al usuario actual de su equipo. @returns {Promise<void>} */
  const handleLeaveTeam = async () => {
    setSubmitting(true);
    try {
      await api.delete('/teams/me/leave');
      toast.show(t('teams.leftTeam'), 'success');
      await fetchMyTeam();
    } catch (e) {
      toast.show(getErrorMessage(e), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  /**
   * Actualiza la línea del usuario en la plantilla del equipo.
   * @param {string} pos
   * @returns {Promise<void>}
   */
  const handleUpdateMyPosition = async (pos) => {
    setSubmitting(true);
    try {
      await api.patch('/teams/me/position', { position: pos });
      toast.show(t('teams.positionUpdated'), 'success');
      await fetchMyTeam();
    } catch (e) {
      toast.show(getErrorMessage(e), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  /**
   * El capitán expulsa a un miembro del equipo.
   * @param {number} teamId
   * @param {number} userId
   * @returns {Promise<void>}
   */
  const handleKick = async (teamId, userId) => {
    setSubmitting(true);
    try {
      await api.delete(`/teams/${teamId}/members/${userId}`);
      toast.show(t('teams.playerKicked'), 'success');
      await fetchMyTeam();
    } catch (e) {
      toast.show(getErrorMessage(e), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  /** Abre el modal de inscripción en torneo si el usuario es capitán. @returns {Promise<void>} */
  const openTournamentsPicker = async () => {
    const captainId = myTeam?.captain?.id;
    const myId = me?.id;
    const isCaptain = !!(captainId && myId && String(captainId) === String(myId));
    if (!isCaptain) {
      toast.show(t('teams.onlyCaptainCanSignup'), 'warning');
      setTournamentsModal(false);
      return;
    }
    setTournamentsModal(true);
    await fetchOpenTournaments();
  };

  /**
   * Inscribe el equipo del usuario en un torneo (solo capitán).
   * @param {number} tournamentId
   * @returns {Promise<void>}
   */
  const handleSignupTournament = async (tournamentId) => {
    if (!myTeam) return;
    const captainId = myTeam?.captain?.id;
    const myId = me?.id;
    const isCaptain = !!(captainId && myId && String(captainId) === String(myId));
    if (!isCaptain) {
      toast.show(t('teams.onlyCaptainCanSignup'), 'warning');
      setTournamentsModal(false);
      return;
    }
    setSubmitting(true);
    try {
      await api.post(
        `/tournaments/${tournamentId}/participants`,
        { teamId: myTeam.id },
        { skipErrorToast: true },
      );
      toast.show(t('teams.teamSignedUp'), 'success');
      setTournamentsModal(false);
    } catch (e) {
      if (getBackendErrorKeyFromError(e) === 'errors.backend.teamNeedsFiveMembers') {
        toast.show(t('teams.needFiveMembers'), 'warning');
      } else {
        toast.show(getErrorMessage(e), 'error');
      }
    } finally {
      setSubmitting(false);
    }
  };

  const captainCanSignup =
    myTeam?.captain?.id && me?.id && String(myTeam.captain.id) === String(me.id);

  return (
    <PageShell>
      <div className="teams-page page-content">
        <header className="teams-hero fade-in">
          <h1 className="teams-hero__title">{t('nav.teams')}</h1>
          <p className="teams-hero__sub">{t('teams.heroSubtitle')}</p>
        </header>

        <Modal open={createModal} onClose={() => setCreateModal(false)} title={t('teams.createTeamTitle')}>
          <label className="teams-field-label">{t('teams.teamNameLabel')}</label>
          <input
            className="teams-input"
            value={teamName}
            onChange={(e) => setTeamName(e.target.value)}
            placeholder="Ej: T1"
          />
          <label className="teams-field-label">{t('teams.tagLabel')}</label>
          <input
            className="teams-input"
            value={teamTag}
            onChange={(e) => setTeamTag(e.target.value.slice(0, 5).toUpperCase())}
            placeholder="Ej: SKT"
            maxLength={5}
          />
          <label className="teams-field-label">{t('teams.yourPositionLabel')}</label>
          <PositionPicker value={createPosition} onChange={setCreatePosition} disabled={submitting} />
          <div className="teams-modal-actions">
            <button type="button" className="teams-modal-cancel" onClick={() => setCreateModal(false)}>
              {t('common.cancel')}
            </button>
            <button
              type="button"
              className="teams-modal-confirm gradient-cta"
              onClick={handleCreateTeam}
              disabled={submitting}
            >
              {submitting ? <span className="teams-spinner teams-spinner--sm" aria-hidden /> : t('common.create')}
            </button>
          </div>
        </Modal>

        <Modal open={searchModal} onClose={() => setSearchModal(false)} title={t('teams.searchTeamTitle')}>
          <label className="teams-field-label">{t('teams.nameOrTagLabel')}</label>
          <input
            className="teams-input"
            value={teamQuery}
            onChange={(e) => setTeamQuery(e.target.value)}
            placeholder="Ej: T1 o SKT"
          />
          <button
            type="button"
            className="teams-btn-outline teams-search-in-modal"
            onClick={searchTeams}
            disabled={searching}
          >
            {searching ? t('common.searching') : t('common.search')}
          </button>
          <div className="teams-modal-list">
            {(teamResults || []).map((team) => (
              <button
                key={team.id}
                type="button"
                className="teams-row teams-row--flat"
                onClick={() => handleSelectTeamToJoin(team)}
              >
                <span className="teams-row-badge">{team.tag}</span>
                <span className="teams-row__info">
                  <p className="teams-row__name">{team.name}</p>
                  <p className="teams-row__meta">
                    {t('teams.searchResultMeta', {
                      count: team.memberCount ?? '—',
                      captain: team.captainUsername ?? '—',
                    })}
                  </p>
                </span>
                <span className="teams-row__cta">{t('teams.joinArrow')}</span>
              </button>
            ))}
          </div>
          <div className="teams-modal-actions">
            <button type="button" className="teams-modal-cancel" onClick={() => setSearchModal(false)}>
              {t('common.close')}
            </button>
          </div>
        </Modal>

        <Modal open={joinModal} onClose={closeJoinModal} title={t('teams.joinTeamTitle')}>
          {joinTeamPreview && (
            <div className="teams-join-preview">
              <span className="teams-row-badge">{joinTeamPreview.tag}</span>
              <div className="teams-join-preview__info">
                <p className="teams-join-preview__name">{joinTeamPreview.name}</p>
                <p className="teams-join-preview__meta">
                  {t('teams.searchResultMeta', {
                    count: joinTeamPreview.memberCount ?? '—',
                    captain: joinTeamPreview.captainUsername ?? '—',
                  })}
                </p>
              </div>
            </div>
          )}
          <label className="teams-field-label">{t('teams.positionLabel')}</label>
          <PositionPicker value={joinPosition} onChange={setJoinPosition} disabled={submitting} />
          <div className="teams-modal-actions">
            <button type="button" className="teams-modal-cancel" onClick={closeJoinModal}>
              {t('common.cancel')}
            </button>
            <button
              type="button"
              className="teams-modal-confirm gradient-cta"
              onClick={handleJoinTeam}
              disabled={submitting}
            >
              {submitting ? <span className="teams-spinner teams-spinner--sm" aria-hidden /> : t('teams.joinButton')}
            </button>
          </div>
        </Modal>

        <Modal
          open={tournamentsModal && captainCanSignup}
          onClose={() => setTournamentsModal(false)}
          title={t('teams.signupTournamentTitle')}
        >
          <p className="teams-modal__hint">{t('teams.onlyCaptainHint')}</p>
          <div className="teams-modal-list teams-modal-list--tall">
            {loadingTournaments ? (
              <div className="teams-centered" style={{ padding: '20px 0' }}>
                <span className="teams-spinner teams-spinner--sm" aria-hidden />
              </div>
            ) : (openTournaments || []).length === 0 ? (
              <p className="teams-open-empty">{t('teams.noOpenTournamentsNow')}</p>
            ) : (
              (openTournaments || []).map((tournament) => (
                <button
                  key={tournament.id}
                  type="button"
                  className="teams-row teams-row--flat"
                  onClick={() => handleSignupTournament(tournament.id)}
                  disabled={submitting}
                >
                  <span className="teams-row__info">
                    <p className="teams-row__name">{tournament.name}</p>
                    <p className="teams-row__meta">
                      {tournament.format || '—'} ·{' '}
                      {tournament.maxTeams ? `Máx. ${tournament.maxTeams}` : '—'}
                    </p>
                  </span>
                  <span className="teams-row__cta">{t('teams.signupArrow')}</span>
                </button>
              ))
            )}
          </div>
          <div className="teams-modal-actions">
            <button type="button" className="teams-modal-cancel" onClick={() => setTournamentsModal(false)}>
              {t('common.close')}
            </button>
            <button
              type="button"
              className="teams-modal-confirm gradient-cta"
              onClick={() => navigate('/tournaments')}
              disabled={submitting}
            >
              {t('teams.seeTournaments')}
            </button>
          </div>
        </Modal>

        {loading ? (
          <div className="teams-centered">
            <span className="teams-spinner" aria-hidden />
          </div>
        ) : isAdmin ? (
          <div className="teams-centered">
            <h2 className="teams-no-team__title">{t('teams.adminPanelTitle')}</h2>
            <p className="teams-no-team__sub">{t('teams.adminNoTeams')}</p>
            <Link to="/admin" className="teams-admin-back">
              {t('teams.goToAdminPanel')}
            </Link>
          </div>
        ) : myTeam ? (
          <MyTeamView
            team={myTeam}
            me={me}
            submitting={submitting}
            onLeave={handleLeaveTeam}
            onKick={handleKick}
            onUpdateMyPosition={handleUpdateMyPosition}
            onOpenTournaments={openTournamentsPicker}
            onGoTournaments={() => navigate('/tournaments')}
          />
        ) : (
          <NoTeamView
            onCreateTeam={() => setCreateModal(true)}
            onJoinTeam={openSearch}
            openTeams={openTeams}
            loadingOpenTeams={loadingOpenTeams}
            onSelectTeam={handleSelectTeamToJoin}
            onRefreshOpenTeams={fetchOpenTeams}
            showOpenTeams={!myTeamOnly}
          />
        )}
      </div>
    </PageShell>
  );
}
