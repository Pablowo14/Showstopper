import React, { useState, useEffect, useCallback } from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import PageShell from '../components/PageShell';
import api from '../services/api';
import './TournamentsPage.css';

const FILTERS = ['ALL', 'OPEN', 'ONGOING', 'FINISHED'];

const STATUS_META = {
  DRAFT: { label: 'BORRADOR', color: '#6b7fa3' },
  OPEN: { label: 'ABIERTO', color: '#27ae60' },
  ONGOING: { label: 'EN CURSO', color: 'var(--boss-gold)' },
  FINISHED: { label: 'FINALIZADO', color: '#636380' },
};

const FORMAT_LABELS = {
  SINGLE_ELIMINATION: 'Elim. Directa',
  DOUBLE_ELIMINATION: 'Doble Eliminación',
  ROUND_ROBIN: 'Liga',
};

/**
 * Chip de etiqueta pequeña para metadatos de la tarjeta de torneo.
 * @param {{ label: string }} props
 * @returns {JSX.Element}
 */
function MetaChip({ label }) {
  return <span className="tour-card__chip">{label}</span>;
}

/**
 * Tarjeta enlazable que resume un torneo para la vista de listado.
 * @param {{ tournament: object, index: number }} props
 * @returns {JSX.Element}
 */
function TournamentCard({ tournament, index }) {
  const { t, i18n } = useTranslation();
  const status = STATUS_META[tournament.status] || STATUS_META.DRAFT;
  const statusLabel = t(`tournament.status.${tournament.status}`, { defaultValue: status.label });
  const formatLabel = t(`tournament.format.${tournament.format}`, {
    defaultValue: FORMAT_LABELS[tournament.format] || tournament.format,
  });
  const locale = i18n.language?.toLowerCase?.().startsWith('en') ? 'en-US' : 'es-ES';
  const startDate = tournament.startDate
    ? new Date(tournament.startDate).toLocaleDateString(locale, {
        day: '2-digit',
        month: 'short',
        year: 'numeric',
      })
    : t('tournamentDetail.toBeConfirmed');

  return (
    <Link
      to={`/tournaments/${tournament.id}`}
      state={{ tournamentName: tournament.name }}
      className="tour-card fade-in"
      style={{ animationDelay: `${index * 80}ms` }}
    >
      <span className="tour-card__accent" style={{ backgroundColor: status.color }} />
      <div className="tour-card__body">
        <div className="tour-card__header">
          <h3 className="tour-card__name">{tournament.name}</h3>
          <span className="tour-card__badge" style={{ borderColor: status.color, color: status.color }}>
            {statusLabel}
          </span>
        </div>
        {tournament.description ? <p className="tour-card__desc">{tournament.description}</p> : null}
        <div className="tour-card__meta">
          <MetaChip label={formatLabel} />
          <MetaChip label={startDate} />
          {tournament.maxTeams ? (
            <MetaChip label={t('tournaments.maxTeamsTeams', { count: tournament.maxTeams })} />
          ) : null}
          {tournament.prizePool ? <MetaChip label={tournament.prizePool} /> : null}
        </div>
        <span className="tour-card__cta">{t('tournaments.viewDetails')}</span>
      </div>
    </Link>
  );
}

/**
 * Vista vacía cuando ningún torneo coincide con el filtro activo.
 * @param {{ filter: string }} props
 * @returns {JSX.Element}
 */
function EmptyState({ filter }) {
  const { t } = useTranslation();
  const label = t(`tournaments.filter.${filter}`, { defaultValue: filter });
  const emptyText =
    filter === 'ALL' ? t('tournaments.emptyAll') : t('tournaments.emptyByStatus', { status: label });

  return (
    <div className="tour-empty fade-in">
      <h2 className="tour-empty__title">{t('tournaments.emptyTitle')}</h2>
      <p className="tour-empty__sub">{emptyText}</p>
    </div>
  );
}

/**
 * Explora, filtra y busca todos los torneos de la plataforma.
 * @returns {JSX.Element}
 */
export default function TournamentsPage() {
  const { t } = useTranslation();
  const [tournaments, setTournaments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [activeFilter, setActiveFilter] = useState('ALL');
  const [q, setQ] = useState('');
  const [hideFinished, setHideFinished] = useState(false);

  const fetchTournaments = useCallback(async () => {
    try {
      const res = await api.get('/tournaments');
      setTournaments(res.data || []);
    } catch (e) {
      console.error('Error cargando torneos:', e.message);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    fetchTournaments();
  }, [fetchTournaments]);

  const onRefresh = () => {
    setRefreshing(true);
    fetchTournaments();
  };

  const filtered = tournaments
    .filter((item) => {
      if (hideFinished && item.status === 'FINISHED') return false;
      if (activeFilter !== 'ALL' && item.status !== activeFilter) return false;
      const qn = (q || '').trim().toLowerCase();
      if (!qn) return true;
      return (item?.name || '').toLowerCase().includes(qn);
    })
    .sort((a, b) => {
      const order = { OPEN: 0, ONGOING: 1, FINISHED: 2, DRAFT: 3 };
      const oa = order[a.status] ?? 99;
      const ob = order[b.status] ?? 99;
      if (oa !== ob) return oa - ob;
      const da = a?.startDate ? new Date(a.startDate).getTime() : 0;
      const db = b?.startDate ? new Date(b.startDate).getTime() : 0;
      if (a.status === 'FINISHED' && b.status === 'FINISHED') return db - da;
      return da - db;
    });

  return (
    <PageShell>
      <section className="page-content tour-page">
        <header className="tour-hero fade-in">
          <h1 className="tour-hero__title">{t('tournaments.title')}</h1>
          <p className="tour-hero__sub">{t('tournaments.subtitle')}</p>
        </header>

        <div className="tour-filters" role="tablist">
          {FILTERS.map((key) => (
            <button
              key={key}
              type="button"
              role="tab"
              aria-selected={activeFilter === key}
              className={`tour-filter${activeFilter === key ? ' tour-filter--active' : ''}`}
              onClick={() => setActiveFilter(key)}
            >
              {t(`tournaments.filter.${key}`)}
            </button>
          ))}
          <button
            type="button"
            className={`tour-filter${hideFinished ? ' tour-filter--active' : ''}`}
            onClick={() => setHideFinished((v) => !v)}
          >
            {hideFinished ? t('tournaments.hidingFinished') : t('tournaments.hideFinished')}
          </button>
        </div>

        <div className="tour-search">
          <input
            type="search"
            className="tour-search__input"
            value={q}
            onChange={(e) => setQ(e.target.value)}
            placeholder={t('tournaments.searchPlaceholder')}
            autoCapitalize="off"
            autoCorrect="off"
          />
          <button
            type="button"
            className="tour-search__refresh"
            onClick={onRefresh}
            disabled={refreshing}
            aria-label="Refresh"
          >
            {refreshing ? '…' : '↻'}
          </button>
        </div>

        {loading ? (
          <div className="tour-loading">
            <div className="tour-loading__spinner" />
            <p>{t('tournaments.loading')}</p>
          </div>
        ) : filtered.length === 0 ? (
          <EmptyState filter={activeFilter} />
        ) : (
          <div className="tour-list">
            {filtered.map((item, i) => (
              <TournamentCard key={item.id} tournament={item} index={i} />
            ))}
          </div>
        )}
      </section>
    </PageShell>
  );
}