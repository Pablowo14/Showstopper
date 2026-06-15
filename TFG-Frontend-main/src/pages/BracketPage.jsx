import React, { useState, useEffect, useCallback } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import PageShell from '../components/PageShell';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { getErrorMessage } from '../utils/errorUtils';
import './BracketPage.css';

const MATCH_STATUS_COLOR = {
  PENDING: 'rgba(255,255,255,0.2)',
  ONGOING: 'var(--boss-gold)',
  FINISHED: '#27ae60',
  DISPUTED: '#e74c3c',
};

/**
 * Etiqueta localizada del estado de una partida del bracket.
 * @param {string} status - Estado del partido (PENDING, ONGOING, FINISHED, DISPUTED).
 * @param {(key: string) => string} t - Función de traducción i18n.
 * @returns {string} Etiqueta localizada del estado.
 */
function getMatchStatusLabel(status, t) {
  if (status === 'FINISHED') return t('bracket.matchStatus.finished');
  if (status === 'ONGOING') return t('bracket.matchStatus.ongoing');
  if (status === 'DISPUTED') return t('bracket.matchStatus.disputed');
  return t('bracket.matchStatus.pending');
}

/**
 * Fila de un equipo dentro de la tarjeta de partida del bracket.
 * @param {{ name: string, score?: number|null, isWinner?: boolean, isLoser?: boolean, isBye?: boolean }} props
 * @returns {JSX.Element}
 */
function TeamRow({ name, score, isWinner, isLoser, isBye }) {
  const rowClass = [
    'bracket-team-row',
    isWinner && 'bracket-team-row--winner',
    isLoser && 'bracket-team-row--loser',
    isBye && 'bracket-team-row--bye',
  ]
    .filter(Boolean)
    .join(' ');

  return (
    <div className={rowClass}>
      {isWinner ? <span className="bracket-team-row__mark">W </span> : null}
      <span className="bracket-team-row__name">{name}</span>
      {score != null ? (
        <span
          className={`bracket-team-row__score${isWinner ? ' bracket-team-row__score--win' : ''}${isLoser ? ' bracket-team-row__score--loss' : ''}`}
        >
          {score}
        </span>
      ) : null}
    </div>
  );
}

/**
 * Tarjeta de partida del bracket con reporte de resultado opcional para admin.
 * @param {{ match: object, isFinal?: boolean, isAdmin?: boolean, onReport: (match: object) => void }} props
 * @returns {JSX.Element}
 */
function BracketMatchCard({ match, isFinal, isAdmin, onReport }) {
  const { t } = useTranslation();
  const { teamA, teamB, winner, status, scoreA, scoreB } = match;
  const sc = MATCH_STATUS_COLOR[status] || 'rgba(255,255,255,0.15)';

  const teamAName = teamA
    ? teamA.name || t('tournamentDetail.teamNumber', { id: teamA.id })
    : t('bracket.bye');
  const teamBName = teamB
    ? teamB.name || t('tournamentDetail.teamNumber', { id: teamB.id })
    : t('bracket.bye');

  const aWins = winner && teamA && winner.id === teamA.id;
  const bWins = winner && teamB && winner.id === teamB.id;
  const canReport = isAdmin && status !== 'FINISHED' && teamA && teamB;

  return (
    <article
      className={`bracket-match${isFinal ? ' bracket-match--final' : ''}`}
      style={{ borderColor: sc }}
    >
      <div className="bracket-match__status">
        <span className="bracket-match__dot" style={{ backgroundColor: sc }} />
        <span style={{ color: sc }}>{getMatchStatusLabel(status, t)}</span>
      </div>
      <TeamRow name={teamAName} score={scoreA} isWinner={aWins} isLoser={bWins && !aWins} isBye={!teamA} />
      <hr className="bracket-match__vs" />
      <TeamRow name={teamBName} score={scoreB} isWinner={bWins} isLoser={aWins && !bWins} isBye={!teamB} />
      {canReport ? (
        <button type="button" className="bracket-match__report" onClick={() => onReport(match)}>
          {t('bracket.reportResult')}
        </button>
      ) : null}
    </article>
  );
}

/**
 * Modal para que los admins introduzcan y envíen marcadores de partida.
 * @param {{ open: boolean, match: object|null, scoreA: string, scoreB: string, setScoreA: (v: string) => void, setScoreB: (v: string) => void, reporting: boolean, onClose: () => void, onSubmit: () => void, t: (key: string) => string }} props
 * @returns {JSX.Element|null}
 */
function ReportModal({ open, match, scoreA, scoreB, setScoreA, setScoreB, reporting, onClose, onSubmit, t }) {
  useEffect(() => {
    if (!open) return undefined;
    const onEsc = (e) => {
      if (e.key === 'Escape') onClose();
    };
    document.addEventListener('keydown', onEsc);
    return () => document.removeEventListener('keydown', onEsc);
  }, [open, onClose]);

  if (!open || !match) return null;

  return (
    <div className="bracket-modal-overlay" role="presentation" onClick={onClose}>
      <div className="bracket-modal fade-in" role="dialog" aria-modal="true" onClick={(e) => e.stopPropagation()}>
        <h2 className="bracket-modal__title">{t('bracket.matchResultTitle')}</h2>
        <div className="bracket-modal__teams">
          <div className="bracket-modal__team">
            <p>{match.teamA?.name || 'BYE'}</p>
            <input
              type="number"
              className="bracket-modal__score"
              value={scoreA}
              onChange={(e) => setScoreA(e.target.value)}
              min={0}
              max={99}
              placeholder="0"
            />
          </div>
          <span className="bracket-modal__vs">VS</span>
          <div className="bracket-modal__team">
            <p>{match.teamB?.name || 'BYE'}</p>
            <input
              type="number"
              className="bracket-modal__score"
              value={scoreB}
              onChange={(e) => setScoreB(e.target.value)}
              min={0}
              max={99}
              placeholder="0"
            />
          </div>
        </div>
        <p className="bracket-modal__hint">{t('bracket.winnerAdvances')}</p>
        <div className="bracket-modal__actions">
          <button type="button" className="bracket-modal__cancel" onClick={onClose}>
            {t('common.cancel')}
          </button>
          <button type="button" className="bracket-modal__confirm gradient-cta" onClick={onSubmit} disabled={reporting}>
            {reporting ? '…' : t('common.confirm')}
          </button>
        </div>
      </div>
    </div>
  );
}

/**
 * Visualización del bracket del torneo con reporte de marcadores para admin.
 * @returns {JSX.Element}
 */
export default function BracketPage() {
  const { tournamentId } = useParams();
  const { isAdmin } = useAuth();
  const toast = useToast();
  const { t } = useTranslation();

  const [tournament, setTournament] = useState(null);
  const [matches, setMatches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [reportModal, setReportModal] = useState(null);
  const [scoreA, setScoreA] = useState('');
  const [scoreB, setScoreB] = useState('');
  const [reporting, setReporting] = useState(false);

  /** Carga metadatos del torneo y partidas del bracket. @returns {Promise<void>} */
  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [tRes, mRes] = await Promise.all([
        api.get(`/tournaments/${tournamentId}`),
        api.get(`/tournaments/${tournamentId}/matches`).catch(() => ({ data: [] })),
      ]);
      setTournament(tRes.data);
      setMatches(mRes.data || []);
    } catch {
      setError(t('bracket.loadFailed'));
    } finally {
      setLoading(false);
    }
  }, [tournamentId, t]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  /**
   * Abre el modal de reporte con los marcadores existentes precargados.
   * @param {object} match - Partido del bracket a reportar.
   * @returns {void}
   */
  const openReport = (match) => {
    setScoreA(match.scoreA != null ? String(match.scoreA) : '');
    setScoreB(match.scoreB != null ? String(match.scoreB) : '');
    setReportModal(match);
  };

  /** Valida marcadores y envía el resultado de la partida a la API. @returns {Promise<void>} */
  const submitReport = async () => {
    const sa = parseInt(scoreA, 10);
    const sb = parseInt(scoreB, 10);
    if (Number.isNaN(sa) || Number.isNaN(sb) || sa < 0 || sb < 0) {
      toast.show(t('bracket.invalidScores'), 'error');
      return;
    }
    setReporting(true);
    try {
      await api.post(`/tournaments/${tournamentId}/matches/${reportModal.id}/report`, {
        scoreA: sa,
        scoreB: sb,
      });
      setReportModal(null);
      toast.show(t('bracket.resultSaved'), 'success');
      loadData();
    } catch (e) {
      toast.show(getErrorMessage(e), 'error');
    } finally {
      setReporting(false);
    }
  };

  const rounds = matches.reduce((acc, m) => {
    const r = m.round || 1;
    if (!acc[r]) acc[r] = [];
    acc[r].push(m);
    return acc;
  }, {});

  const roundNumbers = Object.keys(rounds)
    .map(Number)
    .sort((a, b) => a - b);
  const maxRound = roundNumbers[roundNumbers.length - 1] || 1;

  /**
   * Etiqueta legible de la columna de ronda del bracket.
   * @param {number} r - Número de ronda del bracket.
   * @returns {string} Etiqueta legible (ronda N, semifinal, final).
   */
  const roundLabel = (r) => {
    if (r === maxRound && maxRound > 1) return t('bracket.roundFinal');
    if (r === maxRound - 1 && maxRound > 2) return t('bracket.roundSemifinal');
    return t('bracket.roundN', { n: r });
  };

  if (loading) {
    return (
      <PageShell>
        <div className="page-content bracket-page bracket-page--centered">
          <div className="bracket-loading__spinner" />
          <p className="bracket-loading__text">{t('bracket.loading')}</p>
        </div>
      </PageShell>
    );
  }

  if (error || !tournament) {
    return (
      <PageShell>
        <div className="page-content bracket-page bracket-page--centered">
          <p className="bracket-error">{error || t('bracket.tournamentLoadError')}</p>
          <Link to={`/tournaments/${tournamentId}`} className="bracket-back-btn">
            ← {t('common.back')}
          </Link>
        </div>
      </PageShell>
    );
  }

  const finalMatches = rounds[maxRound];
  const finalMatch = finalMatches?.[0];
  const showChampion =
    finalMatch && finalMatch.status === 'FINISHED' && finalMatch.winner;

  return (
    <PageShell>
      <section className="page-content bracket-page">
        <Link to={`/tournaments/${tournamentId}`} className="bracket-go-back">
          ← {tournament.name?.toUpperCase()}
        </Link>

        <header className="bracket-header fade-in">
          <h1>{t('bracket.title')}</h1>
          <p>{tournament.name}</p>
        </header>

        {roundNumbers.length === 0 ? (
          <div className="bracket-empty fade-in">
            <h2>{t('bracket.notGeneratedYet')}</h2>
            <p>{t('bracket.notGeneratedDesc')}</p>
          </div>
        ) : (
          <div className="bracket-scroll">
            <div className="bracket-row">
              {roundNumbers.map((round, ri) => (
                <div key={round} className="bracket-round fade-in" style={{ animationDelay: `${ri * 80}ms` }}>
                  <div className={`bracket-round__label${round === maxRound ? ' bracket-round__label--final' : ''}`}>
                    {roundLabel(round)}
                  </div>
                  <div className="bracket-round__matches">
                    {(rounds[round] || [])
                      .sort((a, b) => a.position - b.position)
                      .map((match) => (
                        <BracketMatchCard
                          key={match.id}
                          match={match}
                          isFinal={round === maxRound}
                          isAdmin={isAdmin}
                          onReport={openReport}
                        />
                      ))}
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {showChampion ? (
          <div className="bracket-champion fade-in">
            <span className="bracket-champion__label">{t('bracket.champion')}</span>
            <strong>
              {finalMatch.winner.name ||
                t('tournamentDetail.teamNumber', { id: finalMatch.winner.id })}
            </strong>
            {finalMatch.winner.tag ? <span className="bracket-champion__tag">[{finalMatch.winner.tag}]</span> : null}
          </div>
        ) : null}

        <ReportModal
          open={!!reportModal}
          match={reportModal}
          scoreA={scoreA}
          scoreB={scoreB}
          setScoreA={setScoreA}
          setScoreB={setScoreB}
          reporting={reporting}
          onClose={() => setReportModal(null)}
          onSubmit={submitReport}
          t={t}
        />
      </section>
    </PageShell>
  );
}
