import TeamsPage from './TeamsPage';

/**
 * Página «Mi equipo»: misma UI que Equipos, limitada al equipo del usuario.
 * @returns {JSX.Element}
 */
export default function MyTeamPage() {
  return <TeamsPage initialView="MY_TEAM" myTeamOnly />;
}
