import React from 'react';
import './MatchCard.css';

const DDRAGON = 'https://ddragon.leagueoflegends.com/cdn';

const SPELL_MAP = {
  4: 'SummonerFlash',
  6: 'SummonerHaste',
  7: 'SummonerHeal',
  11: 'SummonerSmite',
  12: 'SummonerTeleport',
  13: 'SummonerMana',
  14: 'SummonerDot',
  21: 'SummonerBarrier',
  1: 'SummonerBoost',
  3: 'SummonerExhaust',
  32: 'SummonerSnowball',
};

const POSITION_LABELS = {
  TOP: 'TOP',
  JUNGLE: 'JGL',
  MID: 'MID',
  BOTTOM: 'BOT',
  UTILITY: 'SUP',
};

/**
 * Formatea la duración de la partida en segundos como m:ss.
 * @param {number} secs - Duración en segundos.
 * @returns {string} Duración formateada o guión largo si falta.
 */
export function formatDuration(secs) {
  if (!secs) return '—';
  const m = Math.floor(secs / 60);
  const s = secs % 60;
  return `${m}:${String(s).padStart(2, '0')}`;
}

/**
 * Formatea el tiempo transcurrido desde una partida como etiqueta relativa breve.
 * @param {number} epochMs - Hora de inicio de la partida en milisegundos epoch.
 * @returns {string} Etiqueta relativa (p. ej. "3h", "2d") o cadena vacía si falta.
 */
export function formatTimeAgo(epochMs) {
  if (!epochMs) return '';
  const diff = Date.now() - epochMs;
  const h = Math.floor(diff / 3600000);
  if (h < 1) return '<1h';
  if (h < 24) return `${h}h`;
  const d = Math.floor(h / 24);
  if (d < 30) return `${d}d`;
  return `${Math.floor(d / 30)}m`;
}

/**
 * Muestra el icono de un hechizo de invocador desde Data Dragon.
 * @param {Object} props
 * @param {number} props.spellId - Id de hechizo de invocador de Riot.
 * @param {string} props.version - Cadena de versión de Data Dragon.
 * @returns {JSX.Element}
 */
function SpellIcon({ spellId, version }) {
  const key = SPELL_MAP[spellId];
  if (!key) return <span className="match-card__spell match-card__spell--empty" />;
  return (
    <img
      className="match-card__spell"
      src={`${DDRAGON}/${version}/img/spell/${key}.png`}
      alt=""
    />
  );
}

/**
 * Muestra el icono de un objeto desde Data Dragon, o un hueco vacío.
 * @param {Object} props
 * @param {number} [props.itemId] - Id de objeto de Riot; si es falsy, muestra hueco vacío.
 * @param {string} props.version - Cadena de versión de Data Dragon.
 * @returns {JSX.Element}
 */
function ItemIcon({ itemId, version }) {
  if (!itemId) return <span className="match-card__item match-card__item--empty" />;
  return (
    <img
      className="match-card__item"
      src={`${DDRAGON}/${version}/img/item/${itemId}.png`}
      alt=""
    />
  );
}

/**
 * Tarjeta con el resumen de una partida de League (KDA, build, estadísticas).
 * @param {Object} props
 * @param {Object} props.match - Datos de la partida desde la API.
 * @param {boolean} [props.match.win] - Si el jugador ganó.
 * @param {string} [props.match.championName] - Nombre interno del campeón para la URL del icono.
 * @param {number[]} [props.match.items] - Ids de objetos (hasta 7; el último es el trinket).
 * @param {string} [props.match.gameMode] - Clave de modo de juego de Riot.
 * @param {string} [props.match.teamPosition] - Clave de posición en la línea.
 * @param {number} [props.match.kills]
 * @param {number} [props.match.deaths]
 * @param {number} [props.match.assists]
 * @param {number} [props.match.gameDuration] - Duración en segundos.
 * @param {number} [props.match.cs]
 * @param {number} [props.match.visionScore]
 * @param {number} [props.match.gameCreation] - Hora de inicio en ms epoch.
 * @param {number} [props.match.summoner1Id]
 * @param {number} [props.match.summoner2Id]
 * @param {number} [props.match.champLevel]
 * @param {number} [props.match.kdaRatio]
 * @param {string} [props.version='14.24.1'] - Versión de Data Dragon para URLs de assets.
 * @returns {JSX.Element}
 */
export default function MatchCard({ match, version = '14.24.1' }) {
  const win = match.win;
  const accent = win ? '#4ade80' : '#f87171';
  const accentBg = win ? 'rgba(74,222,128,0.1)' : 'rgba(248,113,113,0.1)';
  const champUrl = match.championName
    ? `${DDRAGON}/${version}/img/champion/${match.championName}.png`
    : null;

  const items = (match.items || []).slice(0, 7);
  const mainItems = items.slice(0, 6);
  const trinket = items[6];

  const mode = match.gameMode === 'CLASSIC' ? 'SoloQ' : match.gameMode || '—';
  const position = POSITION_LABELS[match.teamPosition] || '';
  const kda = `${match.kills}/${match.deaths}/${match.assists}`;
  const csPerMin =
    match.gameDuration > 0 ? ((match.cs / match.gameDuration) * 60).toFixed(1) : '0';

  return (
    <article
      className={`match-card ${win ? 'match-card--win' : 'match-card--loss'}`}
      style={{ borderLeftColor: accent }}
    >
      <div className="match-card__top">
        <div className="match-card__champ-block">
          <div className="match-card__champ-wrap">
            {champUrl ? (
              <img className="match-card__champ-icon" src={champUrl} alt="" />
            ) : (
              <span className="match-card__champ-icon match-card__champ-icon--empty" />
            )}
            <span className="match-card__level">{match.champLevel || ''}</span>
          </div>
          <div className="match-card__spells">
            <SpellIcon spellId={match.summoner1Id} version={version} />
            <SpellIcon spellId={match.summoner2Id} version={version} />
          </div>
        </div>

        <div className="match-card__center">
          <div className="match-card__mode-row">
            <span
              className="match-card__result"
              style={{ color: accent, borderColor: accent, backgroundColor: accentBg }}
            >
              {win ? 'VICTORIA' : 'DERROTA'}
            </span>
            <span className="match-card__mode">
              {mode}
              {position ? ` · ${position}` : ''}
            </span>
          </div>
          <p className="match-card__kda">{kda}</p>
          <p className="match-card__kda-sub">
            {match.kdaRatio != null ? `${match.kdaRatio} KDA` : ''}
            {match.kdaRatio != null ? ' · ' : ''}
            {formatDuration(match.gameDuration)}
          </p>
        </div>

        <div className="match-card__right">
          <p className="match-card__stat">
            {match.cs} <span>CS</span>
          </p>
          <p className="match-card__stat">
            {csPerMin} <span>CS/m</span>
          </p>
          {match.visionScore != null && (
            <p className="match-card__stat">
              {match.visionScore} <span>vis</span>
            </p>
          )}
          <p className="match-card__ago">{formatTimeAgo(match.gameCreation)}</p>
        </div>
      </div>

      <div className="match-card__build">
        <div className="match-card__items">
          {mainItems.map((id, i) => (
            <ItemIcon key={i} itemId={id} version={version} />
          ))}
        </div>
        <div className="match-card__trinket">
          <ItemIcon itemId={trinket} version={version} />
        </div>
      </div>
    </article>
  );
}