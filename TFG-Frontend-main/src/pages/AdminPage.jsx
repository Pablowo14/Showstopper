import React, { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import PageShell from '../components/PageShell';
import api from '../services/api';
import { useToast } from '../context/ToastContext';
import { getErrorMessage } from '../utils/errorUtils';
import { useAuth } from '../context/AuthContext';
import './AdminPage.css';

const A = {
  text: 'var(--text-white)',
  textMuted: 'rgba(230, 230, 230, 0.45)',
  accent: 'var(--boss-gold)',
  success: '#27ae60',
  warning: 'var(--boss-gold)',
  danger: 'rgba(220, 80, 80, 0.95)',
};

const STATUS_LABELS = { DRAFT: 'Borrador', OPEN: 'Abierto', ONGOING: 'En curso', FINISHED: 'Finalizado' };
const STATUS_COLORS = { DRAFT: A.textMuted, OPEN: A.success, ONGOING: A.warning, FINISHED: A.textMuted };
const STATUS_FLOW = { DRAFT: ['OPEN'], OPEN: ['ONGOING'], ONGOING: ['FINISHED'] };
const FORMATS = ['SINGLE_ELIMINATION', 'DOUBLE_ELIMINATION', 'ROUND_ROBIN'];
const FORMAT_LABELS = {
  SINGLE_ELIMINATION: 'Elim. directa',
  DOUBLE_ELIMINATION: 'Doble elim.',
  ROUND_ROBIN: 'Round Robin',
};
const SECTIONS = [
  { id: 'tournaments', label: 'Torneos' },
  { id: 'matches', label: 'Partidos' },
  { id: 'accounts', label: 'Cuentas' },
];

/**
 * Estadística compacta en la cabecera del panel de administración.
 * @param {{ label: string, value: number, color?: string }} props
 * @returns {JSX.Element}
 */
function StatChip({ label, value, color }) {
  return (
    <div className="admin-stat">
      <p className="admin-stat__value" style={{ color }}>{value}</p>
      <p className="admin-stat__label">{label}</p>
    </div>
  );
}

/**
 * Botón de acción con borde usado en tarjetas de torneo y partida.
 * @param {{ label: string, color?: string, onPress: () => void, disabled?: boolean }} props
 * @returns {JSX.Element}
 */
function ActionBtn({ label, color, onPress, disabled, variant }) {
  const className =
    variant === 'danger' ? 'admin-action-btn admin-action-btn--danger' : 'admin-action-btn';
  return (
    <button
      type="button"
      className={className}
      style={color && variant !== 'danger' ? { borderColor: color, color } : undefined}
      onClick={onPress}
      disabled={disabled}
    >
      {label}
    </button>
  );
}

/**
 * Campo de texto o textarea con etiqueta para formularios de admin.
 * @param {{ label: string, value: string, onChange: (v: string) => void, placeholder?: string, multiline?: boolean, inputMode?: string }} props
 * @returns {JSX.Element}
 */
function Field({ label, value, onChange, placeholder, multiline, inputMode }) {
  const common = {
    className: `admin-field__input${multiline ? ' admin-field__input--multiline' : ''}`,
    value,
    onChange: (e) => onChange(e.target.value),
    placeholder: placeholder || '',
  };
  return (
    <div className="admin-field">
      <label className="admin-field__label">{label}</label>
      {multiline ? (
        <textarea {...common} rows={3} />
      ) : (
        <input type="text" inputMode={inputMode} {...common} />
      )}
    </div>
  );
}

/**
 * Panel de administración de torneos, resultados de partidas y cuentas de usuario.
 * @returns {JSX.Element}
 */
export default function AdminPage() {
  const toast = useToast();
  const navigate = useNavigate();
  const { user, refreshUser, logout } = useAuth();
  const [section, setSection] = useState('tournaments');
  const [tournaments, setTournaments] = useState([]);
  const [q, setQ] = useState('');
  const [statusFilter, setStatusFilter] = useState(new Set(['OPEN', 'ONGOING', 'DRAFT', 'FINISHED']));
  const [showFinished, setShowFinished] = useState(true);
  const [matches, setMatches] = useState({});
  const [users, setUsers] = useState([]);
  const [usersLoading, setUsersLoading] = useState(false);
  const [uq, setUq] = useState('');
  const [loading, setLoading] = useState(true);
  const [createModal, setCreateModal] = useState(false);
  const [bracketModal, setBracketModal] = useState(null);
  const [reportModal, setReportModal] = useState(null);
  const [scoreA, setScoreA] = useState('');
  const [scoreB, setScoreB] = useState('');
  const [reporting, setReporting] = useState(false);
  const [verifyingRiot, setVerifyingRiot] = useState(null);
  const [creating, setCreating] = useState(false);
  const [form, setForm] = useState({
    name: '',
    description: '',
    startDate: '',
    format: 'SINGLE_ELIMINATION',
    maxTeams: '8',
    prizePool: '',
  });

  /**
   * Muestra un toast de éxito o error desde el panel de administración.
   * @param {string} msg - Texto del mensaje.
   * @param {boolean} [ok] - Si es true, toast de éxito; si no, de error.
   * @returns {void}
   */
  const showToast = (msg, ok = true) => toast.show(msg, ok ? 'success' : 'error');

  /**
   * Convierte la fecha de inicio del torneo a milisegundos para ordenar.
   * @param {object} t - Objeto torneo con `startDate`.
   * @returns {number} Timestamp en ms o 0 si no hay fecha válida.
   */
  const parseStart = (t) => {
    const ms = t?.startDate ? new Date(t.startDate).getTime() : NaN;
    return Number.isFinite(ms) ? ms : 0;
  };

  const orderedTournaments = React.useMemo(() => {
    const order = { OPEN: 0, ONGOING: 1, DRAFT: 2, FINISHED: 3 };
    return [...tournaments].sort((a, b) => {
      const oa = order[a.status] ?? 99;
      const ob = order[b.status] ?? 99;
      if (oa !== ob) return oa - ob;
      const da = parseStart(a);
      const db = parseStart(b);
      if (a.status === 'FINISHED' && b.status === 'FINISHED') return db - da;
      return da - db;
    });
  }, [tournaments]);

  const groupedTournaments = React.useMemo(() => {
    const groups = { OPEN: [], ONGOING: [], DRAFT: [], FINISHED: [] };
    for (const t of orderedTournaments) {
      const name = (t?.name || '').toLowerCase();
      const qn = (q || '').trim().toLowerCase();
      if (qn && !name.includes(qn)) continue;
      if (!statusFilter.has(t.status)) continue;
      if (!showFinished && t.status === 'FINISHED') continue;
      (groups[t.status] ?? (groups[t.status] = [])).push(t);
    }
    return groups;
  }, [orderedTournaments, q, statusFilter, showFinished]);

  /**
   * Activa o desactiva un estado en el filtro de la lista de torneos.
   * @param {string} s - Estado del torneo (DRAFT, OPEN, ONGOING, FINISHED).
   * @returns {void}
   */
  const toggleStatus = (s) => {
    setStatusFilter((prev) => {
      const next = new Set(prev);
      if (next.has(s)) next.delete(s);
      else next.add(s);
      if (next.size === 0) return new Set(['OPEN', 'ONGOING', 'DRAFT', 'FINISHED']);
      return next;
    });
  };

  /** Verifica acceso de admin y carga todos los torneos. @returns {Promise<void>} */
  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const profile = user || (await refreshUser());
      if (!profile?.isAdmin) {
        navigate('/', { replace: true });
        return;
      }
      const res = await api.get('/tournaments');
      setTournaments(res.data || []);
    } catch {
      navigate('/', { replace: true });
    } finally {
      setLoading(false);
    }
  }, [user, refreshUser, navigate]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  /**
   * Carga las partidas del bracket de un torneo en el estado local.
   * @param {number} tournamentId - Identificador del torneo cuyo bracket se carga.
   * @returns {Promise<void>}
   */
  const loadMatches = useCallback(async (tournamentId) => {
    try {
      const res = await api.get(`/tournaments/${tournamentId}/matches`);
      setMatches((prev) => ({ ...prev, [tournamentId]: res.data || [] }));
    } catch {
      setMatches((prev) => ({ ...prev, [tournamentId]: [] }));
    }
  }, []);

  useEffect(() => {
    if (section === 'matches') {
      tournaments
        .filter((t) => t.status === 'ONGOING' || t.status === 'FINISHED')
        .forEach((t) => loadMatches(t.id));
    }
  }, [section, tournaments, loadMatches]);

  /** Carga todos los usuarios para la sección de cuentas de admin. @returns {Promise<void>} */
  const loadUsers = useCallback(async () => {
    setUsersLoading(true);
    try {
      const res = await api.get('/admin/users');
      setUsers(res.data || []);
    } catch (e) {
      if (e?.response?.status !== 401 && e?.response?.status !== 403) {
        showToast(getErrorMessage(e), false);
      }
      setUsers([]);
    } finally {
      setUsersLoading(false);
    }
  }, [toast]);

  useEffect(() => {
    if (section === 'accounts') loadUsers();
  }, [section, loadUsers]);

  /**
   * Activa o desactiva una cuenta de usuario.
   * @param {number} id - Id del usuario en la plataforma.
   * @param {boolean} nextEnabled - Nuevo valor del flag `enabled`.
   * @returns {Promise<void>}
   */
  const toggleUserEnabled = async (id, nextEnabled) => {
    try {
      const res = await api.patch(`/admin/users/${id}/enabled`, { enabled: nextEnabled });
      const updated = res.data;
      setUsers((prev) => prev.map((u) => (u.id === id ? updated : u)));
      showToast(nextEnabled ? 'Cuenta activada' : 'Cuenta desactivada', true);
    } catch (e) {
      showToast(getErrorMessage(e), false);
    }
  };

  /**
   * Avanza el estado del flujo del torneo (p. ej. OPEN → ONGOING).
   * @param {number} id - Id del torneo.
   * @param {string} newStatus - Nuevo estado (OPEN, ONGOING, etc.).
   * @returns {Promise<void>}
   */
  const changeStatus = async (id, newStatus) => {
    try {
      await api.patch(`/tournaments/${id}/status`, { status: newStatus });
      showToast(`Actualizado a "${STATUS_LABELS[newStatus]}"`, true);
      loadData();
    } catch (e) {
      showToast(getErrorMessage(e), false);
    }
  };

  /**
   * Abre el modal de resultado con los marcadores actuales precargados.
   * @param {object} match - Partido a reportar.
   * @param {number} tournamentId - Torneo al que pertenece el partido.
   * @returns {void}
   */
  const openReportModal = (match, tournamentId) => {
    setScoreA(match.scoreA != null ? String(match.scoreA) : '');
    setScoreB(match.scoreB != null ? String(match.scoreB) : '');
    setReportModal({ match, tournamentId });
  };

  /** Envía marcadores manuales y avanza el bracket. @returns {Promise<void>} */
  const submitReport = async () => {
    if (scoreA === '' || scoreB === '') {
      showToast('Introduce los dos marcadores', false);
      return;
    }
    const sa = parseInt(scoreA, 10);
    const sb = parseInt(scoreB, 10);
    if (Number.isNaN(sa) || Number.isNaN(sb) || sa < 0 || sb < 0) {
      showToast('Los marcadores deben ser números positivos', false);
      return;
    }
    setReporting(true);
    try {
      await api.post(
        `/tournaments/${reportModal.tournamentId}/matches/${reportModal.match.id}/report`,
        { scoreA: sa, scoreB: sb },
      );
      showToast('Resultado registrado correctamente', true);
      setReportModal(null);
      loadMatches(reportModal.tournamentId);
    } catch (e) {
      showToast(getErrorMessage(e), false);
    } finally {
      setReporting(false);
    }
  };

  /**
   * Verifica el resultado de la partida con datos de la API de Riot.
   * @param {number} matchId - Id del partido a verificar.
   * @param {number} tournamentId - Id del torneo.
   * @returns {Promise<void>}
   */
  const verifyWithRiot = async (matchId, tournamentId) => {
    setVerifyingRiot(matchId);
    try {
      await api.post(`/tournaments/${tournamentId}/matches/${matchId}/verify-riot`);
      showToast('Resultado verificado con Riot Games', true);
      loadMatches(tournamentId);
    } catch (e) {
      showToast(getErrorMessage(e), false);
    } finally {
      setVerifyingRiot(null);
    }
  };

  /**
   * Genera el bracket de eliminación de un torneo.
   * @param {number} id
   * @returns {Promise<void>}
   */
  const generateBracket = async (id) => {
    setBracketModal(null);
    try {
      await api.post(`/tournaments/${id}/matches/generate`, { seedByRanking: false });
      showToast('Bracket generado', true);
      loadMatches(id);
    } catch (e) {
      showToast(getErrorMessage(e), false);
    }
  };

  /** Crea un torneo nuevo desde el formulario de admin. @returns {Promise<void>} */
  const createTournament = async () => {
    if (!form.name.trim()) {
      showToast('El nombre es obligatorio', false);
      return;
    }
    if (!form.startDate.trim()) {
      showToast('La fecha es obligatoria', false);
      return;
    }
    setCreating(true);
    try {
      await api.post('/tournaments', {
        name: form.name.trim(),
        description: form.description.trim() || null,
        startDate: new Date(form.startDate).toISOString().replace('Z', ''),
        format: form.format,
        maxTeams: parseInt(form.maxTeams, 10) || 8,
        prizePool: form.prizePool.trim() || null,
      });
      showToast('Torneo creado', true);
      setCreateModal(false);
      setForm({
        name: '',
        description: '',
        startDate: '',
        format: 'SINGLE_ELIMINATION',
        maxTeams: '8',
        prizePool: '',
      });
      loadData();
    } catch (e) {
      showToast(getErrorMessage(e), false);
    } finally {
      setCreating(false);
    }
  };

  /** Cierra sesión de admin y redirige a la home. @returns {Promise<void>} */
  const handleLogout = async () => {
    await logout();
    navigate('/', { replace: true });
  };

  if (loading) {
    return (
      <PageShell showHeader={false}>
        <div className="admin-page admin-page--loading">
          <div className="admin-spinner" aria-hidden="true" />
          <p className="admin-muted">Cargando panel...</p>
        </div>
      </PageShell>
    );
  }

  return (
    <PageShell showHeader={false}>
      <div className="admin-page">
        {createModal && (
          <div
            className="admin-modal-backdrop admin-modal-backdrop--fullscreen admin-modal-backdrop--opaque"
            role="presentation"
            onClick={(e) => e.target === e.currentTarget && setCreateModal(false)}
          >
            <div className="admin-dialog" role="dialog" aria-labelledby="admin-create-title">
              <div className="admin-dialog__header">
                <h2 id="admin-create-title" className="admin-dialog__title">
                  Nuevo torneo
                </h2>
                <button type="button" className="admin-dialog__close" onClick={() => setCreateModal(false)} aria-label="Cerrar">
                  X
                </button>
              </div>

              <div className="admin-dialog__body">
                <Field label="Nombre *" value={form.name} onChange={(v) => setForm((f) => ({ ...f, name: v }))} placeholder="Nombre del torneo" />
                <Field
                  label="Descripción"
                  value={form.description}
                  onChange={(v) => setForm((f) => ({ ...f, description: v }))}
                  placeholder="Descripción opcional"
                  multiline
                />
                <Field
                  label="Fecha inicio (YYYY-MM-DDTHH:MM) *"
                  value={form.startDate}
                  onChange={(v) => setForm((f) => ({ ...f, startDate: v }))}
                  placeholder="2026-06-01T18:00"
                />
                <Field
                  label="Max. equipos"
                  value={form.maxTeams}
                  onChange={(v) => setForm((f) => ({ ...f, maxTeams: v }))}
                  inputMode="numeric"
                />
                <Field label="Premio" value={form.prizePool} onChange={(v) => setForm((f) => ({ ...f, prizePool: v }))} placeholder="Ej: 500€" />

                <span className="admin-field__label">Formato</span>
                <div className="admin-fmt-row">
                  {FORMATS.map((fmt) => (
                    <button
                      key={fmt}
                      type="button"
                      className={`admin-fmt-btn${form.format === fmt ? ' admin-fmt-btn--active' : ''}`}
                      onClick={() => setForm((f) => ({ ...f, format: fmt }))}
                    >
                      {FORMAT_LABELS[fmt]}
                    </button>
                  ))}
                </div>
              </div>

              <div className="admin-dialog__actions">
                <button type="button" className="admin-btn-outline" onClick={() => setCreateModal(false)}>
                  Cancelar
                </button>
                <button type="button" className="admin-btn-accent" onClick={createTournament} disabled={creating}>
                  {creating ? '...' : 'Crear'}
                </button>
              </div>
            </div>
          </div>
        )}

        {bracketModal != null && (
          <div
            className="admin-modal-backdrop"
            role="presentation"
            onClick={(e) => e.target === e.currentTarget && setBracketModal(null)}
          >
            <div className="admin-dialog admin-dialog--bracket" role="dialog" aria-labelledby="admin-bracket-title">
              <h2 id="admin-bracket-title" className="admin-dialog__title">
                Generar bracket
              </h2>
              <p className="admin-muted admin-dialog__hint">
                Se creará el cuadro con los equipos inscritos. Esta acción no se puede deshacer.
              </p>
              <div className="admin-dialog__actions">
                <button type="button" className="admin-btn-outline" onClick={() => setBracketModal(null)}>
                  Cancelar
                </button>
                <button type="button" className="admin-btn-danger" onClick={() => generateBracket(bracketModal)}>
                  Generar
                </button>
              </div>
            </div>
          </div>
        )}

        {reportModal && (
          <div
            className="admin-modal-backdrop"
            role="presentation"
            onClick={(e) => e.target === e.currentTarget && setReportModal(null)}
          >
            <div className="admin-dialog admin-dialog--short" role="dialog" aria-labelledby="admin-report-title">
              <div className="admin-dialog__header">
                <h2 id="admin-report-title" className="admin-dialog__title">
                  Resultado del partido
                </h2>
                <button type="button" className="admin-dialog__close" onClick={() => setReportModal(null)} aria-label="Cerrar">
                  X
                </button>
              </div>

              <div className="admin-report-teams">
                <div className="admin-report-col">
                  <p className="admin-report-name">{reportModal.match.teamA?.name || 'BYE'}</p>
                  <input
                    className="admin-score-input"
                    type="number"
                    min={0}
                    max={99}
                    value={scoreA}
                    onChange={(e) => setScoreA(e.target.value)}
                    placeholder="0"
                    aria-label="Marcador equipo A"
                  />
                </div>
                <span className="admin-report-vs">VS</span>
                <div className="admin-report-col">
                  <p className="admin-report-name">{reportModal.match.teamB?.name || 'BYE'}</p>
                  <input
                    className="admin-score-input"
                    type="number"
                    min={0}
                    max={99}
                    value={scoreB}
                    onChange={(e) => setScoreB(e.target.value)}
                    placeholder="0"
                    aria-label="Marcador equipo B"
                  />
                </div>
              </div>
              <p className="admin-muted admin-report-hint">
                El ganador avanzara automaticamente al siguiente cruce
              </p>

              <div className="admin-dialog__actions">
                <button type="button" className="admin-btn-outline" onClick={() => setReportModal(null)}>
                  Cancelar
                </button>
                <button type="button" className="admin-btn-accent" onClick={submitReport} disabled={reporting}>
                  {reporting ? '...' : 'Confirmar'}
                </button>
              </div>
            </div>
          </div>
        )}

        <header className="admin-topbar">
          <div className="admin-topbar__left">
            <img src="/assets/Logo.png" alt="" className="admin-topbar__logo" width={28} height={28} />
            <div>
              <h1 className="admin-topbar__title">PANEL ADMIN</h1>
              <p className="admin-topbar__sub">Showstopper</p>
            </div>
          </div>
          <button type="button" className="admin-logout" onClick={handleLogout}>
            Salir
          </button>
        </header>

        <nav className="admin-tabs" aria-label="Secciones del panel">
          {SECTIONS.map((s) => (
            <button
              key={s.id}
              type="button"
              className={`admin-tab${section === s.id ? ' admin-tab--active' : ''}`}
              onClick={() => setSection(s.id)}
            >
              {s.label}
            </button>
          ))}
        </nav>

        <main className="admin-content">
          {section === 'tournaments' && (
            <>
              <div className="admin-stats">
                <StatChip label="Total" value={tournaments.length} color={A.text} />
                <StatChip label="Abiertos" value={tournaments.filter((t) => t.status === 'OPEN').length} color={A.success} />
                <StatChip label="En curso" value={tournaments.filter((t) => t.status === 'ONGOING').length} color={A.warning} />
                <StatChip label="Cerrados" value={tournaments.filter((t) => t.status === 'FINISHED').length} color={A.textMuted} />
              </div>

              <div className="admin-filters">
                <input
                  className="admin-search"
                  value={q}
                  onChange={(e) => setQ(e.target.value)}
                  placeholder="Buscar torneo..."
                  autoCapitalize="off"
                  autoCorrect="off"
                />
                <div className="admin-filter-row">
                  {['OPEN', 'ONGOING', 'DRAFT', 'FINISHED'].map((s) => {
                    const sc = STATUS_COLORS[s] || A.textMuted;
                    const active = statusFilter.has(s) && (showFinished || s !== 'FINISHED');
                    return (
                      <button
                        key={s}
                        type="button"
                        className="admin-filter-chip"
                        style={active ? { borderColor: sc, color: sc } : undefined}
                        onClick={() => {
                          if (s === 'FINISHED' && !showFinished) setShowFinished(true);
                          toggleStatus(s);
                        }}
                      >
                        {STATUS_LABELS[s]}
                      </button>
                    );
                  })}
                  <button
                    type="button"
                    className="admin-filter-chip"
                    style={!showFinished ? { borderColor: A.textMuted, color: A.textMuted } : undefined}
                    onClick={() => setShowFinished((v) => !v)}
                  >
                    {showFinished ? 'Ocultar finalizados' : 'Mostrar finalizados'}
                  </button>
                </div>
              </div>

              <button type="button" className="admin-create" onClick={() => setCreateModal(true)}>
                + Nuevo torneo
              </button>

              {tournaments.length === 0 && (
                <p className="admin-muted admin-empty">No hay torneos. Crea el primero.</p>
              )}

              {['OPEN', 'ONGOING', 'DRAFT', 'FINISHED'].map((statusKey) => {
                const list = groupedTournaments[statusKey] || [];
                if (list.length === 0) return null;
                const sc = STATUS_COLORS[statusKey] || A.textMuted;
                return (
                  <section key={statusKey}>
                    <div className="admin-section-header" style={{ borderLeftColor: sc }}>
                      <h3 className="admin-section-header__text" style={{ color: sc }}>
                        {STATUS_LABELS[statusKey]} · {list.length}
                      </h3>
                    </div>
                    {list.map((t) => {
                      const next = STATUS_FLOW[t.status] || [];
                      return (
                        <article key={t.id} className="admin-card">
                          <div className="admin-card__top">
                            <div className="admin-card__body">
                              <h4 className="admin-card__name">{t.name}</h4>
                              <p className="admin-card__format">{FORMAT_LABELS[t.format] || t.format}</p>
                              {!!t.startDate && (
                                <p className="admin-card__meta">Inicio: {new Date(t.startDate).toLocaleString()}</p>
                              )}
                              {t.prizePool && <p className="admin-card__prize">{t.prizePool}</p>}
                            </div>
                            <span className="admin-pill" style={{ borderColor: sc, color: sc }}>
                              {STATUS_LABELS[t.status]}
                            </span>
                          </div>
                          <div className="admin-card__actions">
                            <ActionBtn label="Ver" onPress={() => navigate(`/tournaments/${t.id}`)} />
                            {t.status === 'ONGOING' && (
                              <ActionBtn label="Generar bracket" color={A.accent} onPress={() => setBracketModal(t.id)} />
                            )}
                            {(t.status === 'ONGOING' || t.status === 'FINISHED') && (
                              <ActionBtn label="Ver cuadro" onPress={() => navigate(`/bracket/${t.id}`)} />
                            )}
                            {next.map((ns) => (
                              <ActionBtn
                                key={ns}
                                label={STATUS_LABELS[ns]}
                                color={STATUS_COLORS[ns]}
                                onPress={() => changeStatus(t.id, ns)}
                              />
                            ))}
                          </div>
                        </article>
                      );
                    })}
                  </section>
                );
              })}
            </>
          )}

          {section === 'matches' && (
            <>
              {tournaments.filter((t) => t.status === 'ONGOING' || t.status === 'FINISHED').length === 0 && (
                <p className="admin-muted admin-empty">No hay torneos en curso o finalizados.</p>
              )}

              {tournaments
                .filter((t) => t.status === 'ONGOING' || t.status === 'FINISHED')
                .sort((a, b) => parseStart(a) - parseStart(b))
                .map((t) => {
                  const tMatches = matches[t.id] || [];
                  const sc = STATUS_COLORS[t.status];
                  const rounds = tMatches.reduce((acc, m) => {
                    if (!acc[m.round]) acc[m.round] = [];
                    acc[m.round].push(m);
                    return acc;
                  }, {});

                  return (
                    <section key={t.id} style={{ marginBottom: 24 }}>
                      <div className="admin-match-header">
                        <div className="admin-match-header__info">
                          <h3 className="admin-match-header__name">{t.name}</h3>
                          <span className="admin-pill" style={{ borderColor: sc, color: sc, marginTop: 4 }}>
                            {STATUS_LABELS[t.status]}
                          </span>
                        </div>
                        <div className="admin-match-header__actions">
                          {t.status === 'ONGOING' && (
                            <ActionBtn label="Bracket" color={A.accent} onPress={() => setBracketModal(t.id)} />
                          )}
                          <ActionBtn label="Ver cuadro" onPress={() => navigate(`/bracket/${t.id}`)} />
                        </div>
                      </div>

                      {tMatches.length === 0 ? (
                        <p className="admin-muted" style={{ padding: '12px 4px' }}>
                          Bracket no generado.
                        </p>
                      ) : (
                        Object.keys(rounds)
                          .sort((a, b) => +a - +b)
                          .map((round) => (
                            <div key={round}>
                              <p className="admin-round-label">Ronda {round}</p>
                              {rounds[round]
                                .sort((a, b) => a.position - b.position)
                                .map((m) => {
                                  const aName = m.teamA ? m.teamA.name : 'BYE';
                                  const bName = m.teamB ? m.teamB.name : 'BYE';
                                  const aWin = m.winner && m.teamA && m.winner.id === m.teamA.id;
                                  const bWin = m.winner && m.teamB && m.winner.id === m.teamB.id;
                                  const msc =
                                    m.status === 'FINISHED' ? A.success : m.status === 'ONGOING' ? A.warning : A.textMuted;
                                  const canReport = m.status !== 'FINISHED' && m.teamA && m.teamB;
                                  return (
                                    <div key={m.id} className="admin-match-card">
                                      <div className="admin-match-card__teams">
                                        <p className={`admin-match-team${aWin ? ' admin-match-team--win' : ''}`}>{aName}</p>
                                        <p className={`admin-match-team${bWin ? ' admin-match-team--win' : ''}`}>{bName}</p>
                                      </div>
                                      <div className="admin-match-card__side">
                                        {m.scoreA != null ? (
                                          <p className="admin-match-score">
                                            {m.scoreA} - {m.scoreB}
                                          </p>
                                        ) : (
                                          <p className="admin-match-vs">vs</p>
                                        )}
                                        <span className="admin-pill" style={{ borderColor: msc, color: msc }}>
                                          {m.status === 'FINISHED'
                                            ? 'Final'
                                            : m.status === 'ONGOING'
                                              ? 'En curso'
                                              : 'Pendiente'}
                                        </span>
                                        {canReport && (
                                          <>
                                            <ActionBtn
                                              label="Resultado"
                                              color={A.accent}
                                              onPress={() => openReportModal(m, t.id)}
                                            />
                                            <ActionBtn
                                              label={verifyingRiot === m.id ? '...' : 'Riot Auto'}
                                              color="#c89b3c"
                                              disabled={verifyingRiot === m.id}
                                              onPress={() => verifyWithRiot(m.id, t.id)}
                                            />
                                          </>
                                        )}
                                      </div>
                                    </div>
                                  );
                                })}
                            </div>
                          ))
                      )}
                    </section>
                  );
                })}
            </>
          )}

          {section === 'accounts' && (
            <>
              <div className="admin-filters">
                <input
                  className="admin-search"
                  value={uq}
                  onChange={(e) => setUq(e.target.value)}
                  placeholder="Buscar por nombre, email o invocador..."
                  autoCapitalize="off"
                  autoCorrect="off"
                />
              </div>

              {usersLoading ? (
                <div className="admin-users-loading">
                  <div className="admin-spinner" aria-hidden="true" />
                  <p className="admin-muted">Cargando cuentas...</p>
                </div>
              ) : (
                (users || [])
                  .filter((u) => {
                    const qn = (uq || '').trim().toLowerCase();
                    if (!qn) return true;
                    const name = (u?.username || '').toLowerCase();
                    const email = (u?.email || '').toLowerCase();
                    const riot = (u?.riotSummonerName || '').toLowerCase();
                    return name.includes(qn) || email.includes(qn) || riot.includes(qn);
                  })
                  .map((u) => {
                    const enabled = u?.enabled !== false;
                    const sc = enabled ? A.success : A.danger;
                    return (
                      <article key={u.id} className="admin-user-card">
                        <div className="admin-user-card__info">
                          <p className="admin-user-name">{u.username}</p>
                          <p className="admin-user-email">{u.email}</p>
                          {!!u.riotSummonerName && <p className="admin-user-meta">Riot: {u.riotSummonerName}</p>}
                          {!!(u.discordDisplayName || u.discordUsername || u.discordId) && (
                            <p className="admin-user-meta">
                              Discord: {u.discordDisplayName || u.discordUsername || u.discordId}
                            </p>
                          )}
                          <p className="admin-user-meta">Rol: {u.role}</p>
                        </div>
                        <div className="admin-user-card__side">
                          <span className="admin-pill" style={{ borderColor: sc, color: sc }}>
                            {enabled ? 'Activa' : 'Desactivada'}
                          </span>
                          <ActionBtn
                            label={enabled ? 'Desactivar' : 'Activar'}
                            color={enabled ? A.danger : A.success}
                            variant={enabled ? 'danger' : undefined}
                            onPress={() => toggleUserEnabled(u.id, !enabled)}
                          />
                        </div>
                      </article>
                    );
                  })
              )}
            </>
          )}
        </main>
      </div>
    </PageShell>
  );
}
