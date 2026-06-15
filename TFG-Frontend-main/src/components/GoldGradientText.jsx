/**
 * Muestra texto con el estilo de marca en degradado dorado.
 * @param {Object} props
 * @param {string} props.text - Texto a mostrar (admite saltos de línea con pre-line).
 * @param {string} [props.className=''] - Clases CSS adicionales.
 * @returns {JSX.Element}
 */
export default function GoldGradientText({ text, className = '' }) {
  return (
    <span
      className={`gold-gradient-text ${className}`.trim()}
      style={{ whiteSpace: 'pre-line' }}
    >
      {text}
    </span>
  );
}
