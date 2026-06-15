import React, { useState, useEffect, useCallback } from 'react';
import { Link, useParams, useLocation, useSearchParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import PageShell from '../components/PageShell';
import MatchCard from '../components/MatchCard';
import api from '../services/api';
import { resolvePlayerRiotId } from '../lib/playerProfile';
import './PlayerProfilePage.css';

const PAGE_SIZE = 5;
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
 * Color hexadecimal para la insignia de un tier de ranked.
 * @param {string} [tier] - Tier de ranked (p. ej. GOLD, MASTER).
 * @returns {string} Color hexadecimal para la insignia.
 */
const getRankColor = (tier) => RANK_COLORS[tier?.toUpperCase()] || RANK_COLORS.UNRANKED;

/**
 * Barra horizontal con la proporción de victorias y derrotas.
 * @param {{ wins?: number, losses?: number }} props - Victorias y derrotas para la barra.
 * @returns {JSX.Element|null} Barra de proporción o null si no hay partidas.
 */
function WinBar({ wins, losses }) {
  const total = (wins || 0) + (losses || 0);
  if (total === 0) return null;
  const pct = Math.round((wins / total) * 100);
  return (
    <div className="pp-win-bar" aria-hidden="true">
      <span className="pp-win-bar__wins" style={{ width: `${pct}%` }} />
      <span className="pp-win-bar__losses" style={{ width: `${100 - pct}%` }} />
    </div>
  );
}

/**
 * Perfil público de jugador Riot con estadísticas ranked e historial de partidas.
 * @returns {JSX.Element}
 */
export default function PlayerProfilePage() {
  const { id } = useParams();
  const location = useLocation();
  const [searchParams] = useSearchParams();
  const { gameName, tagLine } = resolvePlayerRiotId({
    id,
    searchParams,
    state: location.state,
  });
  const { t } = useTranslation();

  const [profile, setProfile] = useState(null);
  const [platformEntry, setPlatformEntry] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [ddVersion, setDdVersion] = useState(DDRAGON_FALLBACK);
  const [matches, setMatches] = useState([]);
  const [matchOffset, setMatchOffset] = useState(0);
  const [loadingMore, setLoadingMore] = useState(false);
  const [hasMore, setHasMore] = useState(true);

  /**
   * Añade la siguiente página de partidas ranked a la lista.
   * @param {number} offset - Desplazamiento en el historial de partidas ranked.
   * @param {object[]} currentMatches - Lista acumulada de partidas ya cargadas.
   * @returns {Promise<void>}
   */
  const loadMore = useCallback(
    async (offset, currentMatches) => {
      if (!gameName || !tagLine) return;
      if (offset > 0) setLoadingMore(true);
      try {
        const res = await api.get('/players/matches', {
          params: { gameName, tagLine, offset, count: PAGE_SIZE },
        });
        const newMatches = res.data || [];
        setMatches([...currentMatches, ...newMatches]);
        setMatchOffset(offset + PAGE_SIZE);
        if (newMatches.length < PAGE_SIZE) setHasMore(false);
      } catch {
        if (offset > 0) setHasMore(false);
      } finally {
        setLoadingMore(false);
      }
    },
    [gameName, tagLine],
  );

  /** Carga perfil, versión DDragon, entrada en ranking y partidas iniciales. @returns {Promise<void>} */
  const load = useCallback(async () => {
    if (!gameName || !tagLine) {
      setError(t('playerProfile.notFound'));
      setLoading(false);
      return;
    }

    setLoading(true);
    setError('');
    setMatches([]);
    setMatchOffset(0);
    setHasMore(true);
    setPlatformEntry(null);

    try {
      const [profileRes, versionsRes, lbRes] = await Promise.all([
        api.get('/players/search', { params: { gameName, tagLine } }),
        fetch('https://ddragon.leagueoflegends.com/api/versions.json')
          .then((r) => r.json())
          .catch(() => [DDRAGON_FALLBACK]),
        api.get('/leaderboard').catch(() => ({ data: [] })),
      ]);
      const p = profileRes.data;
      setProfile(p);
      const initialMatches = p.recentMatches || [];
      setMatches(initialMatches);
      setMatchOffset(PAGE_SIZE);
      if (initialMatches.length < PAGE_SIZE) setHasMore(false);
      if (versionsRes?.[0]) setDdVersion(versionsRes[0]);

      const riotId = `${gameName}#${tagLine}`.toLowerCase();
      const found = (lbRes.data || []).find(
        (entry) => (entry.riotSummonerName || '').toLowerCase() === riotId,
      );
      if (found) setPlatformEntry(found);
    } catch (e) {
      if (e.response?.status === 404) {
        setError(t('playerProfile.notFound'));
      } else {
        setError(t('playerProfile.loadErrorTryAgain'));
      }
    } finally {
      setLoading(false);
    }
  }, [gameName, tagLine, t]);

  useEffect(() => {
    load();
  }, [load]);

  if (!gameName || !tagLine) {
    return (
      <PageShell>
        <div className="page-content pp-page pp-page--centered">
          <p className="pp-error">{t('playerProfile.notFound')}</p>
          <Link to="/players" className="pp-back-btn">
            {t('common.back')}
          </Link>
        </div>
      </PageShell>
    );
  }

  if (loading) {
    return (
      <PageShell>
        <div className="page-content pp-page pp-page--centered">
          <div className="pp-loading__spinner" />
          <p className="pp-loading__text">{t('playerProfile.loading')}</p>
        </div>
      </PageShell>
    );
  }

  if (error) {
    return (
      <PageShell>
        <div className="page-content pp-page pp-page--centered">
          <p className="pp-error">{error}</p>
          <Link to="/players" className="pp-back-btn">
            {t('common.back')}
          </Link>
        </div>
      </PageShell>
    );
  }

  if (!profile) return null;

  const rankColor = getRankColor(profile.rankTier);
  const isUnranked = !profile.rankTier || profile.rankTier === 'UNRANKED';
  const iconUrl =
    profile.profileIconId != null
      ? `https://ddragon.leagueoflegends.com/cdn/${ddVersion}/img/profileicon/${profile.profileIconId}.png`
      : null;
  const total = (profile.wins || 0) + (profile.losses || 0);
  const winRate =
    profile.winRate ?? (total > 0 ? `${Math.round((profile.wins / total) * 100)}%` : '—');
  const rankLabel = isUnranked
    ? t('playerProfile.unrankedUpper')
    : `${profile.rankTier} ${profile.rankDivision}`;

  return (
    <PageShell>
      <section className="page-content pp-page">
        <Link to="/players" className="pp-go-back">
          ← {t('common.back')}
        </Link>

        <article className="pp-card fade-in" style={{ borderColor: `${rankColor}44` }}>
          <div className="pp-card__glow" style={{ background: `linear-gradient(180deg, ${rankColor}18, transparent)` }} />
          <div className="pp-card__header">
            <div className="pp-avatar" style={{ borderColor: rankColor }}>
              {iconUrl ? (
                <img src={iconUrl} alt="" />
              ) : (
                <span className="pp-avatar__letter">{profile.gameName?.[0]?.toUpperCase()}</span>
              )}
              {profile.summonerLevel != null ? (
                <span className="pp-avatar__level">{profile.summonerLevel}</span>
              ) : null}
            </div>
            <div className="pp-card__meta">
              <h1>{profile.gameName}</h1>
              <p className="pp-card__tag">#{profile.tagLine}</p>
              <span className="pp-rank-pill" style={{ borderColor: rankColor, color: rankColor }}>
                {rankLabel}
                {!isUnranked ? <span> · {profile.leaguePoints} LP</span> : null}
              </span>
            </div>
          </div>

          <div className="pp-stats">
            <div>
              <strong style={{ color: '#4ade80' }}>{profile.wins ?? 0}</strong>
              <span>{t('playerProfile.wins')}</span>
            </div>
            <div>
              <strong style={{ color: '#f87171' }}>{profile.losses ?? 0}</strong>
              <span>{t('playerProfile.losses')}</span>
            </div>
            <div>
              <strong style={{ color: '#60a5fa' }}>{winRate}</strong>
              <span>{t('playerProfile.winrate')}</span>
            </div>
            <div>
              <strong>{total}</strong>
              <span>{t('playerProfile.games')}</span>
            </div>
          </div>

          <WinBar wins={profile.wins} losses={profile.losses} />
        </article>

        {platformEntry ? (
          <article className="pp-platform fade-in">
            <span className="pp-platform__badge">SHOWSTOPPER</span>
            <div className="pp-platform__stats">
              <div>
                <strong>#{platformEntry.position}</strong>
                <span>{t('playerProfile.positionUpper')}</span>
              </div>
              <div>
                <strong style={{ color: '#4ade80' }}>{platformEntry.soloWins || 0}</strong>
                <span>{t('playerProfile.winsUpper')}</span>
              </div>
              <div>
                <strong style={{ color: '#60a5fa' }}>{platformEntry.winRate || '0%'}</strong>
                <span>{t('playerProfile.winrateUpper')}</span>
              </div>
            </div>
          </article>
        ) : null}

        <h2 className="pp-section-title">{t('playerProfile.rankedMatches')}</h2>

        {matches.length > 0 ? (
          <>
            <div className="pp-matches">
              {matches.map((m, i) => (
                <div key={m.matchId || i} className="fade-in" style={{ animationDelay: `${Math.min(i, 4) * 60}ms` }}>
                  <MatchCard match={m} version={ddVersion} />
                </div>
              ))}
            </div>
            {hasMore ? (
              <button
                type="button"
                className="pp-load-more"
                onClick={() => loadMore(matchOffset, matches)}
                disabled={loadingMore}
              >
                {loadingMore ? '…' : t('playerProfile.loadMore5')}
              </button>
            ) : null}
            {!hasMore && matches.length > PAGE_SIZE ? (
              <p className="pp-no-more">{t('playerProfile.noMoreRanked')}</p>
            ) : null}
          </>
        ) : (
          <p className="pp-no-matches">{t('playerProfile.noRecentRanked')}</p>
        )}
      </section>
    </PageShell>
  );
}
