/**
 * Mapeo de mensajes del backend (GlobalExceptionHandler) a claves i18n.
 */
import i18n from 'i18next';

/** Mensajes exactos del backend (GlobalExceptionHandler y servicios). */
const EXACT_KEYS = {
  'Email o contraseña incorrectos': 'errors.backend.badCredentials',
  'Esta cuenta se creó con Discord. Inicia sesión con Discord o establece una contraseña en tu perfil (Dashboard).':
    'errors.backend.discordOnlyLogin',
  'Las contraseñas no coinciden.': 'errors.backend.passwordMismatch',
  'Indica tu contraseña actual para cambiarla.': 'errors.backend.passwordCurrentRequired',
  'La contraseña actual no es correcta.': 'errors.backend.passwordCurrentWrong',
  'Tu cuenta ha sido desactivada. Contacta con el administrador.': 'errors.backend.accountDisabled',
  'No tienes permisos para realizar esta acción': 'errors.backend.accessDenied',
  'El cuerpo de la petición no es un JSON válido': 'errors.backend.malformedRequest',
  'Ha ocurrido un error inesperado. Inténtalo de nuevo más tarde.': 'errors.backend.internalError',
  'Usuario no encontrado': 'errors.backend.userNotFound',
  'Usuario no autenticado': 'errors.backend.notAuthenticated',
  'Usuario no autenticado.': 'errors.backend.notAuthenticated',
  'Ya perteneces a un equipo.': 'errors.backend.alreadyInTeam',
  'Nombre de equipo ya existe.': 'errors.backend.teamNameExists',
  'Este equipo está inactivo.': 'errors.backend.teamInactive',
  'Solo el capitán tiene permiso para expulsar miembros.': 'errors.backend.captainOnlyKick',
  'No puedes expulsarte a ti mismo. Usa la opción de \'Salir del equipo\' o \'Disolver\'.':
    'errors.backend.cannotKickSelf',
  'No perteneces a ningún equipo.': 'errors.backend.notInAnyTeam',
  'El torneo no está abierto para inscripciones': 'errors.backend.tournamentNotOpen',
  'Solo el capitán puede inscribir al equipo': 'errors.backend.captainOnlySignup',
  'El equipo ya está inscrito en este torneo': 'errors.backend.teamAlreadyRegistered',
  'El equipo debe tener 5 integrantes para inscribirse en un torneo.': 'errors.backend.teamNeedsFiveMembers',
  'Todos los integrantes del equipo deben tener la cuenta de Riot vinculada para inscribirse.':
    'errors.backend.allMembersNeedRiot',
  'El torneo ya está completo': 'errors.backend.tournamentFull',
  'No tienes permiso para desinscribir a este equipo': 'errors.backend.cannotUnregisterTeam',
  'El torneo debe estar en estado ONGOING para generar el bracket': 'errors.backend.tournamentMustOngoing',
  'No hay equipos inscritos para generar el bracket': 'errors.backend.noTeamsForBracket',
  'El bracket ya ha sido generado para este torneo': 'errors.backend.bracketAlreadyGenerated',
  'El match ya está finalizado': 'errors.backend.matchAlreadyFinished',
  'Match not found': 'errors.backend.matchNotFound',
  'El match no tiene los dos equipos asignados todavía': 'errors.backend.matchMissingTeams',
  'No se encontró ninguna partida reciente entre ambos equipos. Asegúrate de haber jugado la partida personalizada.':
    'errors.backend.noRecentMatchBetweenTeams',
  'Torneo no encontrado': 'errors.backend.tournamentNotFound',
  'No hay verificación pendiente o ha expirado. Vuelve a iniciar el link.': 'errors.backend.riotLinkPendingExpired',
  'No se pudo consultar tu perfil en Riot para verificar. Inténtalo de nuevo.': 'errors.backend.riotProfileCheckFailed',
  'Ese Riot ID ya está vinculado a otra cuenta.': 'errors.backend.riotIdAlreadyLinked',
  'No se pudo obtener el PUUID de Riot.': 'errors.backend.riotPuuidFailed',
  'Ese Discord ya está vinculado a otra cuenta.': 'errors.backend.discordAlreadyLinked',
  'Discord OAuth no está configurado (client-id).': 'errors.backend.discordNotConfigured',
  'Discord OAuth no está configurado (redirect-uri).': 'errors.backend.discordNotConfigured',
  'Redirect URI no permitido.': 'errors.backend.discordRedirectNotAllowed',
  'Discord OAuth no está configurado (client-id/secret).': 'errors.backend.discordNotConfigured',
  'Usuario inválido para link de Discord.': 'errors.backend.discordInvalidUser',
  'Falta el code de Discord.': 'errors.backend.discordMissingCode',
  'State inválido o expirado.': 'errors.backend.discordInvalidState',
  'State no corresponde con el usuario actual.': 'errors.backend.discordStateMismatch',
  'No se pudo obtener el id de Discord.': 'errors.backend.discordIdFailed',
  'No se pudo intercambiar el code por token de Discord.': 'errors.backend.discordTokenExchangeFailed',
  'Discord no devolvió access_token.': 'errors.backend.discordNoAccessToken',
  'No se pudo obtener el perfil de Discord.': 'errors.backend.discordProfileFailed',
  'Jugador no encontrado': 'errors.backend.playerNotFound',
  'Jugador no encontrado en Riot Games': 'errors.backend.playerNotFoundRiot',
  'Connection error': 'errors.network',
  'Error de conexión': 'errors.network',
  'Cuenta de Riot no encontrada': 'errors.backend.playerNotFoundRiot',
};

/** Mensajes con parámetros dinámicos. */
const PATTERNS = [
  {
    re: /^El nombre de usuario '(.+)' ya está en uso$/,
    key: 'errors.backend.usernameInUse',
    params: (m) => ({ username: m[1] }),
  },
  {
    re: /^El email '(.+)' ya está registrado$/,
    key: 'errors.backend.emailRegistered',
    params: (m) => ({ email: m[1] }),
  },
  {
    re: /^La posición (.+) ya está ocupada\.$/,
    key: 'errors.backend.positionTaken',
    params: (m) => ({ position: m[1] }),
  },
  {
    re: /^Los jugadores del equipo '(.+)' no tienen cuenta de Riot vinculada$/,
    key: 'errors.backend.teamNoRiotLinked',
    params: (m) => ({ teamName: m[1] }),
  },
  {
    re: /^Verificación no completada\. Cambia tu icono al ID (\d+) y vuelve a confirmar\./,
    key: 'errors.backend.riotVerificationIncomplete',
    params: (m) => ({ iconId: m[1] }),
  },
  {
    re: /^Parámetro requerido ausente: (.+)$/,
    key: 'errors.backend.missingParameter',
    params: (m) => ({ name: m[1] }),
  },
  {
    re: /^Valor inválido para el parámetro '(.+)': (.+)$/,
    key: 'errors.backend.invalidParameter',
    params: (m) => ({ name: m[1], value: m[2] }),
  },
  {
    re: /^Torneo no encontrado con ID: (\d+)$/,
    key: 'errors.backend.tournamentNotFoundId',
    params: (m) => ({ id: m[1] }),
  },
  {
    re: /^El equipo no existe con ID: (\d+)$/,
    key: 'errors.backend.teamNotFoundId',
    params: (m) => ({ id: m[1] }),
  },
  {
    re: /^Usuario no encontrado: (.+)$/,
    key: 'errors.backend.userNotFoundEmail',
    params: (m) => ({ email: m[1] }),
  },
  {
    re: /^Usuario no encontrado con ID: (\d+)$/,
    key: 'errors.backend.userNotFoundId',
    params: (m) => ({ id: m[1] }),
  },
  {
    re: /^No se pudo obtener el historial de partidas de Riot: (.+)$/,
    key: 'errors.backend.riotHistoryFailed',
    params: (m) => ({ detail: m[1] }),
  },
  {
    re: /^No se pudo iniciar la verificación de Riot: (.+)$/,
    key: 'errors.backend.riotVerificationStartFailed',
    params: (m) => ({ detail: m[1] }),
  },
  {
    re: /^Error al buscar jugador: (.+)$/,
    key: 'errors.backend.playerSearchFailed',
    params: (m) => ({ detail: m[1] }),
  },
  {
    re: /^Error: (.+)$/,
    key: 'errors.backend.genericWithDetail',
    params: (m) => ({ detail: m[1] }),
  },
];

/**
 * Devuelve la clave i18n si el mensaje del backend está mapeado.
 * @param {string} message
 * @returns {string|null}
 */
export function getBackendErrorKey(message) {
  if (!message || typeof message !== 'string') return null;
  const trimmed = message.trim();
  if (EXACT_KEYS[trimmed]) return EXACT_KEYS[trimmed];
  for (const { re, key } of PATTERNS) {
    if (re.test(trimmed)) return key;
  }
  return null;
}

/**
 * Traduce un mensaje crudo del backend al idioma actual.
 * @param {string} message
 * @returns {string|null} texto traducido o null si no hay mapeo
 */
export function translateBackendMessage(message) {
  if (!message || typeof message !== 'string') return null;
  const trimmed = message.trim();
  const exactKey = EXACT_KEYS[trimmed];
  if (exactKey) return i18n.t(exactKey);

  for (const { re, key, params } of PATTERNS) {
    const match = trimmed.match(re);
    if (match) return i18n.t(key, params(match));
  }

  return null;
}
