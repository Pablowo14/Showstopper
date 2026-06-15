/**
 * Redirect URI de OAuth Discord: raíz del origen actual (localhost o IP LAN).
 * Debe coincidir con DISCORD_ALLOWED_REDIRECT_URIS y con el portal de Discord.
 * @returns {string}
 */
export function getDiscordOAuthRedirectUri() {
  return `${window.location.origin}/`;
}
