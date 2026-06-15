import React, { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import PageShell from '../components/PageShell';
import api from '../services/api';
import { playerProfilePath } from '../lib/playerProfile';
import './LeaderboardPage.css';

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
  UNRANKED: '#555566',
};

const MEDAL = { 1: '🥇', 2: '🥈', 3: '🥉' };

/**
 * Divide un Riot ID e indica si se puede enlazar al perfil.
 * @param {string} [riotSummonerName] - Riot ID completo (p. ej. "Nombre#TAG").
 * @returns {{ gameName: string, tagLine: string, canView: boolean }}
 */
function parseRiotId(riotSummonerName) {
  const riotId = riotSummonerName || '';
  const hashIdx = riotId.lastIndexOf('#');
  const gameName = hashIdx > 0 ? riotId.slice(0, hashIdx) : riotId;
  const tagLine = hashIdx > 0 ? riotId.slice(hashIdx + 1) : '';
  return { gameName, tagLine, canView: !!(gameName && tagLine) };
}

/**
 * Ranking de la plataforma con jugadores ranked y navegación al perfil.
 * @returns {JSX.Element}
 */
export default function LeaderboardPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [players, setPlayers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [ddVersion, setDdVersion] = useState(DDRAGON_FALLBACK);

  /**
   * Carga leaderboard y versión de Data Dragon para iconos.
   * @returns {Promise<void>}
   */
  const fetchData = useCallback(async () => {
    try {
      const [lb, ver] = await Promise.all([
        api.get('/leaderboard'),
        fetch('https://ddragon.leagueoflegends.com/api/versions.json')
          .then((r) => r.json())
          .catch(() => [DDRAGON_FALLBACK]),
      ]);
      setPlayers(lb.data || []);
      if (ver?.[0]) setDdVersion(ver[0]);
    } catch (e) {
      console.error('Leaderboard error:', e.message);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    fetchData();
  }, [fetchData]);

  /** Vuelve a cargar el ranking (botón actualizar). */
  const onRefresh = () => {
    setRefreshing(true);
    fetchData();
  };

  /**
   * Abre el perfil público de un jugador del ranking.
   * @param {string} gameName - Nombre del Riot ID.
   * @param {string} tagLine - Etiqueta del Riot ID.
   * @returns {void}
   */
  const openProfile = (gameName, tagLine) => {
    navigate(playerProfilePath(gameName, tagLine));
  };

  return (
    <PageShell className="lb-page">
      <header className="lb-hero fade-in">
        <div className="lb-hero__text">
          <h1 className="lb-hero__title">{t('leaderboard.title')}</h1>
          <p className="lb-hero__sub">{t('leaderboard.subtitle')}</p>
        </div>
        {!loading && (
          <button
            type="button"
            className="lb-refresh"
            onClick={onRefresh}
            disabled={refreshing}
            aria-label="Refresh"
          >
            {refreshing ? <span className="lb-spinner lb-spinner--sm" aria-hidden /> : '↻'}
          </button>
        )}
      </header>

      {loading ? (
        <div className="lb-centered">
          <span className="lb-spinner" aria-hidden />
          <p className="lb-centered__text">{t('common.loading')}</p>
        </div>
      ) : players.length === 0 ? (
        <div className="lb-centered">
          <p className="lb-empty">{t('leaderboard.empty')}</p>
        </div>
      ) : (
        <div className="lb-table fade-in">
          <div className="lb-table__head" role="row">
            <span className="lb-col lb-col--pos lb-col--label">#</span>
            <span className="lb-col lb-col--player lb-col--label">{t('leaderboard.colPlayer')}</span>
            <span className="lb-col lb-col--rank lb-col--label">{t('leaderboard.colRank')}</span>
            <span className="lb-col lb-col--wr lb-col--label">WR</span>
          </div>

          <ul className="lb-rows">
            {players.map((p, i) => {
              const rc = RANK_COLORS[p.rankTier] || RANK_COLORS.UNRANKED;
              const isUnranked = !p.rankTier || p.rankTier === 'UNRANKED';
              const iconUrl = p.profileIconId
                ? `https://ddragon.leagueoflegends.com/cdn/${ddVersion}/img/profileicon/${p.profileIconId}.png`
                : null;
              const medal = MEDAL[p.position];
              const { gameName, tagLine, canView } = parseRiotId(p.riotSummonerName);
              const rowClass = `lb-row fade-in${p.position <= 3 ? ' lb-row--top' : ''}${canView ? ' lb-row--clickable' : ''}`;

              const inner = (
                <>
                  <span className="lb-col lb-col--pos">
                    {medal ? <span className="lb-medal">{medal}</span> : <span className="lb-pos">{p.position}</span>}
                  </span>

                  <span className="lb-col lb-col--player">
                    {iconUrl ? (
                      <img
                        src={iconUrl}
                        alt=""
                        className="lb-avatar"
                        style={{ borderColor: rc }}
                        width={36}
                        height={36}
                      />
                    ) : (
                      <span className="lb-avatar lb-avatar--fallback" style={{ borderColor: rc }}>
                        <span className="lb-avatar__letter" style={{ color: rc }}>
                          {p.username?.[0]?.toUpperCase()}
                        </span>
                      </span>
                    )}
                    <span className="lb-player-meta">
                      <span className="lb-player-name">{p.riotSummonerName || p.username}</span>
                      <span className="lb-player-games">
                        {t('leaderboard.games', { count: (p.soloWins || 0) + (p.soloLosses || 0) })}
                        {canView ? t('leaderboard.viewProfileSuffix') : ''}
                      </span>
                    </span>
                  </span>

                  <span className="lb-col lb-col--rank">
                    <span className="lb-rank" style={{ color: rc }}>
                      {isUnranked ? t('leaderboard.na') : p.rankTier}
                    </span>
                    {!isUnranked && (
                      <span className="lb-div" style={{ color: rc }}>
                        {p.rankDivision}
                      </span>
                    )}
                  </span>

                  <span className="lb-col lb-col--wr lb-wr">{p.winRate}</span>
                </>
              );

              return (
                <li key={`${p.username}-${p.position}`}>
                  {canView ? (
                    <button
                      type="button"
                      className={rowClass}
                      style={{ animationDelay: `${i * 40}ms` }}
                      onClick={() => openProfile(gameName, tagLine)}
                    >
                      {inner}
                    </button>
                  ) : (
                    <div className={rowClass} style={{ animationDelay: `${i * 40}ms` }}>
                      {inner}
                    </div>
                  )}
                </li>
              );
            })}
          </ul>
        </div>
      )}
    </PageShell>
  );
}
