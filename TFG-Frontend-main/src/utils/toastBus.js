/**
 * Bus global ligero de eventos toast.
 * Permite que código no React (p. ej. interceptores de axios) dispare toasts en la UI.
 */

const listeners = new Set();

/**
 * Emite un toast a todos los suscriptores registrados.
 * @param {string} message texto a mostrar
 * @param {'error'|'success'|'warning'|'info'} [type='error'] variante visual
 * @returns {void}
 */
export function emitToast(message, type = 'error') {
  for (const fn of listeners) {
    try {
      fn({ message, type });
    } catch {
    }
  }
}

/**
 * Se suscribe al bus de toasts.
 *
 * @param {(payload: { message: string, type: string }) => void} listener callback a ejecutar cuando se emite un toast
 * @returns {() => void} función de cleanup/unsubscribe
 */
export function subscribeToToasts(listener) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

