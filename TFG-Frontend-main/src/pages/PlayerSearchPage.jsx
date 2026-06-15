import React, { useState, useCallback, useEffect, useRef } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import PageShell from '../components/PageShell';
import api from '../services/api';
import { playerProfilePath } from '../lib/playerProfile';
import './PlayerSearchPage.css';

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

/**
 * Divide un Riot ID en game name y tag line.
 * @param {string} [riotSummonerName] - Riot ID completo (p. ej. "Nombre#TAG").
 * @returns {{ gameName: string, tagLine: string, riotId: string }}
 */
function parseRiotId(riotSummonerName) {
  const riotId = riotSummonerName || '';
  const hashIdx = riotId.lastIndexOf('#');
  const gameName = hashIdx > 0 ? riotId.slice(0, hashIdx) : riotId;
  const tagLine = hashIdx > 0 ? riotId.slice(hashIdx + 1) : '';
  return { gameName, tagLine, riotId };
}

/**
 * Búsqueda de jugadores por Riot ID con accesos rápidos desde el ranking.
 * @returns {JSX.Element}
 */
export default function PlayerSearchPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const autoHandled = useRef(false);

  const presetGame = searchParams.get('gameName');
  const presetTag = searchParams.get('tagLine');
  const presetAuto = searchParams.get('autoSearch');

  const [query, setQuery] = useState(
    presetGame && presetTag ? `${presetGame}#${presetTag}` : ''
  );
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [topPlayers, setTopPlayers] = useState([]);
  const [ddVersion, setDdVersion] = useState(DDRAGON_FALLBACK);

  /**
   * Navega al perfil público del jugador.
   * @param {string} gameName - Nombre del Riot ID.
   * @param {string} tagLine - Etiqueta del Riot ID.
   * @returns {void}
   */
  const goToProfile = useCallback(
    (gameName, tagLine) => {
      navigate(playerProfilePath(gameName, tagLine));
    },
    [navigate]
  );

  useEffect(() => {
    if (!autoHandled.current && presetAuto && presetGame && presetTag) {
      autoHandled.current = true;
      goToProfile(presetGame, presetTag);
    }

    Promise.allSettled([
      api.get('/leaderboard'),
      fetch('https://ddragon.leagueoflegends.com/api/versions.json').then((r) => r.json()),
    ]).then(([lbRes, verRes]) => {
      if (lbRes.status === 'fulfilled') setTopPlayers((lbRes.value.data || []).slice(0, 5));
      if (verRes.status === 'fulfilled' && verRes.value?.[0]) setDdVersion(verRes.value[0]);
    });
  }, [presetAuto, presetGame, presetTag, goToProfile]);

  /**
   * Valida el formato Nombre#TAG y abre el perfil.
   * @param {React.FormEvent} [e] - Evento de envío del formulario de búsqueda.
   * @returns {void}
   */
  const handleSearch = useCallback(
    (e) => {
      e?.preventDefault();
      const trimmed = query.trim();
      if (!trimmed) return;
      if (!trimmed.includes('#')) {
        setError(t('playerSearch.invalidFormat'));
        return;
      }
      const hashIdx = trimmed.lastIndexOf('#');
      const rawName = trimmed.slice(0, hashIdx);
      const rawTag = trimmed.slice(hashIdx + 1);
      if (!rawName || !rawTag) {
        setError(t('playerSearch.invalidFormat'));
        return;
      }
      setError('');
      goToProfile(rawName.trim(), rawTag.trim());
    },
    [query, t, goToProfile]
  );

  /**
   * Atajo desde la lista de top jugadores.
   * @param {string} riotId - Riot ID completo para rellenar el campo.
   * @param {string} gameName - Nombre del invocador.
   * @param {string} tagLine - Etiqueta del invocador.
   * @returns {void}
   */
  const pickPlayer = (riotId, gameName, tagLine) => {
    setQuery(riotId);
    setError('');
    goToProfile(gameName, tagLine);
  };

  return (
    <PageShell className="ps-page">
      <div className="page-content ps-content">
        <header className="ps-header fade-in">
          <h1 className="ps-header__title">{t('playerSearch.title')}</h1>
          <p className="ps-header__sub">{t('playerSearch.subtitle')}</p>
        </header>

        <form className="ps-search fade-in" onSubmit={handleSearch}>
          <div className="ps-search__row">
            <input
              type="text"
              className="ps-search__input"
              value={query}
              onChange={(e) => {
                setQuery(e.target.value);
                setError('');
              }}
              placeholder={t('playerSearch.placeholder')}
              autoCapitalize="off"
              autoCorrect="off"
              spellCheck={false}
              aria-invalid={!!error}
            />
            <button type="submit" className="ps-search__btn gradient-cta" disabled={loading}>
              {loading ? <span className="ps-spinner" aria-hidden /> : t('playerSearch.searchButton')}
            </button>
          </div>
          <p className="ps-search__hint">{t('playerSearch.hint')}</p>
        </form>

        {error ? (
          <div className="ps-error fade-in" role="alert">
            {error}
          </div>
        ) : null}

        {!loading && !error ? (
          <section className="ps-empty fade-in">
            <h2 className="ps-empty__title">{t('playerSearch.emptyTitle')}</h2>
            <p className="ps-empty__sub">{t('playerSearch.emptySubtitle')}</p>

            {topPlayers.length > 0 ? (
              <>
                <p className="ps-top-label">{t('playerSearch.topPlatformPlayers')}</p>
                <ul className="ps-top-list">
                  {topPlayers.map((p, i) => {
                    const { gameName, tagLine, riotId } = parseRiotId(p.riotSummonerName);
                    if (!gameName || !tagLine) return null;

                    const rc = RANK_COLORS[p.rankTier] || RANK_COLORS.UNRANKED;
                    const iconUrl = p.profileIconId
                      ? `https://ddragon.leagueoflegends.com/cdn/${ddVersion}/img/profileicon/${p.profileIconId}.png`
                      : null;
                    const isUnranked = !p.rankTier || p.rankTier === 'UNRANKED';

                    return (
                      <li key={`${riotId}-${i}`}>
                        <button
                          type="button"
                          className="ps-player-row"
                          onClick={() => pickPlayer(riotId, gameName, tagLine)}
                        >
                          <span className="ps-player-row__left">
                            <span className="ps-player-pos">#{p.position}</span>
                            {iconUrl ? (
                              <img
                                src={iconUrl}
                                alt=""
                                className="ps-player-avatar"
                                style={{ borderColor: rc }}
                                width={36}
                                height={36}
                              />
                            ) : (
                              <span
                                className="ps-player-avatar ps-player-avatar--fallback"
                                style={{ borderColor: rc }}
                              >
                                <span className="ps-player-avatar__letter" style={{ color: rc }}>
                                  {gameName?.[0]?.toUpperCase()}
                                </span>
                              </span>
                            )}
                            <span className="ps-player-meta">
                              <span className="ps-player-name">{gameName}</span>
                              <span className="ps-player-rank" style={{ color: rc }}>
                                {isUnranked
                                  ? t('playerSearch.unranked')
                                  : `${p.rankTier} ${p.rankDivision}`}
                                {!isUnranked && <span className="ps-player-wr"> · {p.winRate}</span>}
                              </span>
                            </span>
                          </span>
                          <span className="ps-player-arrow" aria-hidden>
                            →
                          </span>
                        </button>
                      </li>
                    );
                  })}
                </ul>
              </>
            ) : null}
          </section>
        ) : null}
      </div>
    </PageShell>
  );
}
