import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import PageShell from '../components/PageShell';
import GoldGradientText from '../components/GoldGradientText';
import api from '../services/api';
import './HomePage.css';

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

const STATUS_COLOR = { OPEN: '#27ae60', ONGOING: 'var(--boss-gold)', FINISHED: '#636380' };

/**
 * Tarjeta destacada de funcionalidad en la página de inicio.
 * @param {Object} props
 * @param {string} props.stat - Estadística o etiqueta breve mostrada de forma prominente.
 * @param {string} props.title - Título de la funcionalidad.
 * @param {string} props.desc - Descripción de la funcionalidad.
 * @returns {JSX.Element}
 */
function FeatureCard({ stat, title, desc }) {
  return (
    <article className="home-feature fade-in">
      <p className="home-feature__stat">{stat}</p>
      <h3 className="home-feature__title">{title}</h3>
      <p className="home-feature__desc">{desc}</p>
    </article>
  );
}

/**
 * Página de inicio pública con hero, funcionalidades, torneos activos y mejores jugadores.
 * @returns {JSX.Element}
 */
export default function HomePage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [upcomingTournaments, setUpcomingTournaments] = useState([]);
  const [topPlayers, setTopPlayers] = useState([]);
  const [ddVersion, setDdVersion] = useState('14.24.1');

  useEffect(() => {
    fetch('https://ddragon.leagueoflegends.com/api/versions.json')
      .then((r) => r.json())
      .then((v) => v?.[0] && setDdVersion(v[0]))
      .catch(() => {});

    api
      .get('/tournaments')
      .then((r) => {
        const open = (r.data || []).filter((x) => x.status === 'OPEN' || x.status === 'ONGOING');
        setUpcomingTournaments(open.slice(0, 3));
      })
      .catch(() => {});

    api
      .get('/leaderboard')
      .then((r) => setTopPlayers((r.data || []).slice(0, 5)))
      .catch(() => {});
  }, []);

  return (
    <PageShell>
      <section className="home-hero fade-in">
        <GoldGradientText text={`THE\nBOSS`} className="home-hero__title" />
        <p className="home-hero__subtitle">{t('home.heroSubtitle')}</p>
        <button type="button" className="home-cta gradient-cta" onClick={() => navigate('/register')}>
          {t('home.ctaRegister')}
        </button>
      </section>

      <section className="page-content home-features">
        <FeatureCard stat="5v5" title={t('home.feature1Title')} desc={t('home.feature1Desc')} />
        <FeatureCard stat="TOP" title={t('home.feature2Title')} desc={t('home.feature2Desc')} />
      </section>

      {upcomingTournaments.length > 0 && (
        <section className="page-content home-section fade-in">
          <div className="home-section__header">
            <h2 className="home-section__title">{t('home.activeTournaments')}</h2>
            <Link to="/tournaments" className="home-section__more">
              {t('common.seeAllArrow')}
            </Link>
          </div>
          {upcomingTournaments.map((tour) => {
            const sc = STATUS_COLOR[tour.status] || '#888';
            const sl = t(`tournament.status.${tour.status}`, { defaultValue: tour.status });
            const fl = t(`tournament.format.${tour.format}`, { defaultValue: tour.format });
            return (
              <Link
                key={tour.id}
                to={`/tournaments/${tour.id}`}
                state={{ tournamentName: tour.name }}
                className="home-tournament-row"
              >
                <span className="home-tournament-row__accent" style={{ backgroundColor: sc }} />
                <div className="home-tournament-row__info">
                  <strong>{tour.name}</strong>
                  <span>
                    {fl} · {tour.prizePool || t('home.noPrizeDefined')}
                  </span>
                </div>
                <span className="home-tournament-row__badge" style={{ borderColor: sc, color: sc }}>
                  {sl}
                </span>
              </Link>
            );
          })}
        </section>
      )}

      {topPlayers.length > 0 && (
        <section className="page-content home-section fade-in">
          <div className="home-section__header">
            <h2 className="home-section__title">{t('home.topPlayers')}</h2>
            <Link to="/leaderboard" className="home-section__more">
              {t('home.seeLeaderboardArrow')}
            </Link>
          </div>
          {topPlayers.map((p, i) => {
            const rc = RANK_COLORS[p.rankTier] || RANK_COLORS.UNRANKED;
            const iconUrl = p.profileIconId
              ? `https://ddragon.leagueoflegends.com/cdn/${ddVersion}/img/profileicon/${p.profileIconId}.png`
              : null;
            return (
              <div key={p.position ?? i} className="home-player-row">
                <span className={`home-player-row__pos ${i < 3 ? 'home-player-row__pos--top' : ''}`}>
                  #{p.position}
                </span>
                {iconUrl ? (
                  <img src={iconUrl} alt="" className="home-player-row__icon" />
                ) : (
                  <span className="home-player-row__icon home-player-row__icon--fallback">
                    {p.username?.[0]?.toUpperCase()}
                  </span>
                )}
                <div className="home-player-row__info">
                  <strong>{p.riotSummonerName || p.username}</strong>
                  <span style={{ color: rc }}>
                    {p.rankTier === 'UNRANKED' ? t('home.unranked') : `${p.rankTier} ${p.rankDivision}`}
                  </span>
                </div>
                <span className="home-player-row__wr">{p.winRate}</span>
              </div>
            );
          })}
        </section>
      )}
    </PageShell>
  );
}
