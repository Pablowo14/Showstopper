/**
 * Construye la ruta URL del perfil público de un jugador (Riot ID).
 * @param {string} gameName
 * @param {string} tagLine
 * @returns {string} path con query params gameName y tagLine
 */
export function playerProfilePath(gameName, tagLine) {
  const slug = `${encodeURIComponent(gameName)}--${encodeURIComponent(tagLine)}`;
  const qs = new URLSearchParams({ gameName, tagLine });
  return `/players/${slug}?${qs.toString()}`;
}

/**
 * Resuelve gameName y tagLine desde el id de ruta, query o state de navegación.
 * @param {{ id?: string, searchParams: URLSearchParams, state?: { gameName?: string, tagLine?: string } }} options
 * @returns {{ gameName: string, tagLine: string }}
 */
export function resolvePlayerRiotId({ id, searchParams, state }) {
  let gameName = searchParams.get('gameName') || state?.gameName || '';
  let tagLine = searchParams.get('tagLine') || state?.tagLine || '';

  if ((!gameName || !tagLine) && id) {
    const decoded = decodeURIComponent(id);

    const dashIdx = decoded.indexOf('--');
    if (dashIdx > 0) {
      try {
        gameName = decodeURIComponent(decoded.slice(0, dashIdx));
        tagLine = decodeURIComponent(decoded.slice(dashIdx + 2));
      } catch {
        gameName = decoded.slice(0, dashIdx);
        tagLine = decoded.slice(dashIdx + 2);
      }
    } else {
      const hashIdx = decoded.lastIndexOf('#');
      if (hashIdx > 0) {
        gameName = decoded.slice(0, hashIdx);
        tagLine = decoded.slice(hashIdx + 1);
      }
    }
  }

  return { gameName, tagLine };
}
