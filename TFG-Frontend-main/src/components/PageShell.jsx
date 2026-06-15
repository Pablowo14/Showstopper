import Header from './Header';

/**
 * Contenedor de layout con contenido principal desplazable y cabecera fija opcional.
 * @param {Object} props
 * @param {import('react').ReactNode} props.children - Contenido de la página en el área de scroll.
 * @param {boolean} [props.showHeader=true] - Si se muestra la cabecera de la aplicación.
 * @param {string} [props.className=''] - Clases CSS adicionales para la raíz del shell.
 * @returns {JSX.Element}
 */
export default function PageShell({ children, showHeader = true, className = '' }) {
  return (
    <div className={`page-shell ${className}`.trim()}>
      <main className="page-shell__scroll">{children}</main>
      {showHeader && <Header />}
    </div>
  );
}
