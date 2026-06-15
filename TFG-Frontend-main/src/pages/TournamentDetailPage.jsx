import React, { useState, useEffect, useCallback } from 'react';
import { Link, useParams, useLocation } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import PageShell from '../components/PageShell';
import api from '../services/api';
import { useToast } from '../context/ToastContext';
import { getErrorMessage } from '../utils/errorUtils';
import { useAuth } from '../context/AuthContext';
import './TournamentDetailPage.css';

const STATUS_META = {
  DRAFT: { label: 'BORRADOR', color: '#6b7fa3', bg: 'rgba(107,127,163,0.12)' },
  OPEN: { label: 'ABIERTO', color: '#27ae60', bg: 'rgba(39,174,96,0.12)' },
  ONGOING: { label: 'EN CURSO', color: 'var(--boss-gold)', bg: 'rgba(201,171,90,0.12)' },
  FINISHED: { label: 'FINALIZADO', color: '#636380', bg: 'rgba(99,99,128,0.12)' },
};

const FORMAT_LABELS = {
  SINGLE_ELIMINATION: 'Eliminación Directa',
  DOUBLE_ELIMINATION: 'Doble Eliminación',
  ROUND_ROBIN: 'Liga Round Robin',
};

/**
 * Diálogo superpuesto accesible que se cierra con Escape.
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
    <div className="td-modal-overlay" role="presentation" onClick={onClose}>
      <div
        className="td-modal fade-in"
        role="dialog"
        aria-modal="true"
        onClick={(e) => e.stopPropagation()}
      >
        {title ? <h2 className="td-modal__title">{title}</h2> : null}
        {children}
      </div>
    </div>
  );
}

/**
 * Par etiqueta/valor para la cuadrícula de metadatos del torneo.
 * @param {{ title: string, value: string }} props
 * @returns {JSX.Element}
 */
function InfoCard({ title, value }) {
  return (
    <div className="td-info-card">
      <span className="td-info-card__label">{title}</span>
      <span className="td-info-card__value">{value}</span>
    </div>
  );
}

/**
 * CTA que invita a iniciar sesión antes de inscribirse.
 * @returns {JSX.Element}
 */
function LoginPrompt() {
  const { t } = useTranslation();
  return (
    <div className="td-prompt">
      <p>{t('tournamentDetail.loginToSignup')}</p>
      <Link to="/login" className="td-prompt__btn">
        {t('tournamentDetail.loginArrow')}
      </Link>
    </div>
  );
}

/**
 * Mensaje de éxito cuando el equipo del usuario ya está inscrito.
 * @param {{ teamName?: string }} props
 * @returns {JSX.Element}
 */
function AlreadyRegistered({ teamName }) {
  const { t } = useTranslation();
  return (
    <div className="td-status-info td-status-info--success">
      <p>
        {teamName
          ? t('tournamentDetail.teamAlreadyRegisteredNamed', { teamName })
          : t('tournamentDetail.teamAlreadyRegistered')}
      </p>
    </div>
  );
}

/**
 * CTA que dirige a usuarios sin equipo a la página de equipos.
 * @returns {JSX.Element}
 */
function NoTeamPrompt() {
  const { t } = useTranslation();
  return (
    <div className="td-prompt">
      <p>{t('tournamentDetail.needTeamToSignup')}</p>
      <Link to="/teams" className="td-prompt__btn">
        {t('tournamentDetail.goToTeamsArrow')}
      </Link>
    </div>
  );
}

/**
 * Aviso de que solo el capitán del equipo puede inscribirse en torneos.
 * @param {{ teamName?: string }} props
 * @returns {JSX.Element}
 */
function NotCaptainNote({ teamName }) {
  const { t } = useTranslation();
  return (
    <div className="td-status-info">
      <p>{t('tournamentDetail.onlyCaptainCanSignupNamed', { teamName })}</p>
    </div>
  );
}

/**
 * Vista de detalle del torneo con flujo de inscripción y lista de participantes.
 * @returns {JSX.Element}
 */
export default function TournamentDetailPage() {
  const { id: tournamentId } = useParams();
  const location = useLocation();
  const toast = useToast();
  const { isLoggedIn, user, refreshUser } = useAuth();
  const { t, i18n } = useTranslation();

  const [tournament, setTournament] = useState(null);
  const [participants, setParticipants] = useState([]);
  const [loading, setLoading] = useState(true);
  const [userTeam, setUserTeam] = useState(null);
  const [userId, setUserId] = useState(null);
  const [alreadyRegistered, setAlreadyRegistered] = useState(false);
  const [isAdmin, setIsAdmin] = useState(false);
  const [registering, setRegistering] = useState(false);
  const [confirmModal, setConfirmModal] = useState(false);

  /** Carga torneo, participantes y estado de inscripción del equipo del usuario. @returns {Promise<void>} */
  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [tRes, pRes] = await Promise.all([
        api.get(`/tournaments/${tournamentId}`),
        api.get(`/tournaments/${tournamentId}/participants`).catch(() => ({ data: [] })),
      ]);
      setTournament(tRes.data);
      const parts = pRes.data || [];
      setParticipants(parts);

      if (isLoggedIn) {
        try {
          const profile = user || (await refreshUser());
          setUserId(profile.id);
          setIsAdmin(!!profile.isAdmin);

          const teamRes = await api.get('/teams/me').catch(() => ({ data: null }));
          const team = teamRes.data;
          setUserTeam(team || null);

          if (team) {
            setAlreadyRegistered(parts.some((p) => p.teamId === team.id));
          }
        } catch {
          /* no team */
        }
      }
    } catch (e) {
      console.error('Error cargando torneo:', getErrorMessage(e));
    } finally {
      setLoading(false);
    }
  }, [tournamentId, isLoggedIn, user, refreshUser]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  /** Inscribe el equipo del usuario en este torneo vía API. @returns {Promise<void>} */
  const handleRegister = async () => {
    if (!userTeam) return;
    setRegistering(true);
    setConfirmModal(false);
    try {
      await api.post(`/tournaments/${tournamentId}/participants`, { teamId: userTeam.id });
      toast.show(t('tournamentDetail.registerSuccess'), 'success');
      setAlreadyRegistered(true);
      loadData();
    } catch (e) {
      toast.show(getErrorMessage(e), 'error');
    } finally {
      setRegistering(false);
    }
  };

  const pageTitle = tournament?.name || location.state?.tournamentName;

  if (loading) {
    return (
      <PageShell>
        <div className="page-content td-page td-page--centered">
          <div className="td-loading__spinner" />
          <p className="td-loading__text">{t('common.loading')}</p>
        </div>
      </PageShell>
    );
  }

  if (!tournament) {
    return (
      <PageShell>
        <div className="page-content td-page td-page--centered">
          <p className="td-error">{t('tournamentDetail.notFound')}</p>
          <Link to="/tournaments" className="td-back-btn">
            ← {t('common.back')}
          </Link>
        </div>
      </PageShell>
    );
  }

  const status = STATUS_META[tournament.status] || STATUS_META.DRAFT;
  const statusLabel = t(`tournament.status.${tournament.status}`, { defaultValue: status.label });
  const formatLabel = t(`tournament.formatLong.${tournament.format}`, {
    defaultValue: FORMAT_LABELS[tournament.format] || tournament.format,
  });
  const locale = i18n.language?.toLowerCase?.().startsWith('en') ? 'en-US' : 'es-ES';
  const startDate = tournament.startDate
    ? new Date(tournament.startDate).toLocaleDateString(locale, {
        weekday: 'long',
        day: '2-digit',
        month: 'long',
        year: 'numeric',
      })
    : t('tournamentDetail.toBeConfirmed');

  const isCaptain = userTeam && userTeam.captain && userTeam.captain.id === userId;

  return (
    <PageShell>
      <section className="page-content td-page">
        <Link to="/tournaments" className="td-go-back">
          ← {t('nav.tournaments')}
        </Link>

        <header className="td-hero fade-in" style={{ background: `linear-gradient(180deg, ${status.bg}, transparent)` }}>
          <span className="td-hero__badge" style={{ borderColor: status.color, color: status.color }}>
            {statusLabel}
          </span>
          <h1 className="td-hero__title">{pageTitle}</h1>
          {tournament.description ? <p className="td-hero__desc">{tournament.description}</p> : null}
        </header>

        <div className="td-info-grid fade-in">
          <InfoCard title={t('tournamentDetail.infoFormat')} value={formatLabel} />
          <InfoCard title={t('tournamentDetail.infoStartDate')} value={startDate} />
          {tournament.maxTeams ? (
            <InfoCard
              title={t('tournamentDetail.infoTeams')}
              value={t('tournamentDetail.maxTeams', { count: tournament.maxTeams })}
            />
          ) : null}
          {tournament.prizePool ? (
            <InfoCard title={t('tournamentDetail.infoPrize')} value={tournament.prizePool} />
          ) : null}
        </div>

        <section className="td-cta fade-in">
          {tournament.status === 'OPEN' ? (
            isAdmin ? (
              <div className="td-status-info td-status-info--muted">
                <p>{t('tournamentDetail.adminNoTournaments')}</p>
              </div>
            ) : !isLoggedIn ? (
              <LoginPrompt />
            ) : alreadyRegistered ? (
              <AlreadyRegistered teamName={userTeam?.name} />
            ) : !userTeam ? (
              <NoTeamPrompt />
            ) : !isCaptain ? (
              <NotCaptainNote teamName={userTeam?.name} />
            ) : (
              <button type="button" className="td-register-btn gradient-cta" onClick={() => setConfirmModal(true)}>
                {t('tournamentDetail.signupMyTeam')}
              </button>
            )
          ) : tournament.status === 'ONGOING' ? (
            <>
              <div className="td-status-info td-status-info--gold">
                <p>{t('tournamentDetail.ongoingClosed')}</p>
              </div>
              <Link to={`/bracket/${tournamentId}`} className="td-bracket-btn">
                {t('tournamentDetail.viewBracketArrow')}
              </Link>
            </>
          ) : tournament.status === 'FINISHED' ? (
            <>
              <div className="td-status-info td-status-info--finished">
                <p>{t('tournamentDetail.finished')}</p>
              </div>
              <Link to={`/bracket/${tournamentId}`} className="td-bracket-btn">
                {t('tournamentDetail.viewFinalResultArrow')}
              </Link>
            </>
          ) : null}
        </section>

        <section className="td-participants fade-in">
          <h2 className="td-section-title">
            {t('tournamentDetail.participantsTitle')}
            <span className="td-section-title__count"> ({participants.length})</span>
          </h2>

          {participants.length === 0 ? (
            <p className="td-no-participants">{t('tournamentDetail.noParticipants')}</p>
          ) : (
            <ul className="td-participant-list">
              {participants.map((p, i) => (
                <li key={p.id} className="td-participant-row fade-in" style={{ animationDelay: `${i * 60}ms` }}>
                  <span className="td-participant-row__num">{i + 1}</span>
                  <div className="td-participant-row__info">
                    <strong>{p.teamName || t('tournamentDetail.teamNumber', { id: p.teamId })}</strong>
                    {p.registeredAt ? (
                      <span>
                        {t('tournamentDetail.registeredOn', {
                          date: new Date(p.registeredAt).toLocaleDateString(locale),
                        })}
                      </span>
                    ) : null}
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>

        <Modal open={confirmModal} onClose={() => setConfirmModal(false)} title={t('tournamentDetail.confirmTitle')}>
          <p className="td-modal__body">
            {t('tournamentDetail.confirmBodyLine1')}
            <br />
            <strong className="text-gold">
              {userTeam?.name} [{userTeam?.tag}]
            </strong>
            <br />
            {t('tournamentDetail.confirmBodyLine2')} <strong>{tournament.name}</strong>.
          </p>
          <div className="td-modal__actions">
            <button type="button" className="td-modal__cancel" onClick={() => setConfirmModal(false)}>
              {t('common.cancel')}
            </button>
            <button
              type="button"
              className="td-modal__confirm gradient-cta"
              onClick={handleRegister}
              disabled={registering}
            >
              {registering ? '…' : t('tournamentDetail.confirmButton')}
            </button>
          </div>
        </Modal>
      </section>
    </PageShell>
  );
}
