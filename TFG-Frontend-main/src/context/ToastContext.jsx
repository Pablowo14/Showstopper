import React, { createContext, useContext, useRef, useState, useCallback, useEffect } from 'react';
import { subscribeToToasts } from '../utils/toastBus';
import './ToastContext.css';

const TOAST_DURATION = 3500;

const VARIANTS = {
  error: { bg: '#3d0d1a', border: '#c0394e', icon: '✕', iconColor: '#f87171', textColor: '#fecaca' },
  success: { bg: '#0d2e1a', border: '#22c55e', icon: '✓', iconColor: '#4ade80', textColor: '#bbf7d0' },
  warning: { bg: '#2e1f00', border: '#c9ab5a', icon: '⚠', iconColor: '#c9ab5a', textColor: '#fde68a' },
  info: { bg: '#0d1a3d', border: '#4a6fa5', icon: 'ℹ', iconColor: '#93c5fd', textColor: '#bfdbfe' },
};

const ToastContext = createContext(null);

/**
 * Provee toasts en pantalla y escucha el bus global (`toastBus`).
 * @param {{ children: React.ReactNode }} props
 * @returns {React.ReactElement}
 */
export function ToastProvider({ children }) {
  const [visible, setVisible] = useState(false);
  const [message, setMessage] = useState('');
  const [type, setType] = useState('error');
  const timerRef = useRef(null);

  /** Oculta el toast visible. */
  const hide = useCallback(() => setVisible(false), []);

  /**
   * Muestra un toast con auto-ocultado.
   * @param {string} msg mensaje
   * @param {'error'|'success'|'warning'|'info'} [toastType='error']
   */
  const show = useCallback(
    (msg, toastType = 'error') => {
      if (timerRef.current) clearTimeout(timerRef.current);
      setMessage(msg);
      setType(toastType);
      setVisible(true);
      timerRef.current = setTimeout(hide, TOAST_DURATION);
    },
    [hide],
  );

  useEffect(() => {
    const unsubscribe = subscribeToToasts(({ message: msg, type: toastType }) => {
      if (typeof msg === 'string' && msg.trim()) show(msg, toastType);
    });
    return unsubscribe;
  }, [show]);

  const variant = VARIANTS[type] || VARIANTS.error;

  return (
    <ToastContext.Provider value={{ show }}>
      {children}
      {visible && (
        <div
          className="toast-container"
          style={{ animation: 'slideDown 0.25s ease' }}
          role="alert"
        >
          <div
            className="toast"
            style={{
              backgroundColor: variant.bg,
              borderColor: variant.border,
            }}
          >
            <span className="toast-icon" style={{ borderColor: variant.border, color: variant.iconColor }}>
              {variant.icon}
            </span>
            <p className="toast-message" style={{ color: variant.textColor }}>
              {message}
            </p>
            <button type="button" className="toast-close" style={{ color: variant.iconColor }} onClick={hide}>
              ×
            </button>
          </div>
        </div>
      )}
    </ToastContext.Provider>
  );
}

/**
 * Hook para mostrar toasts desde componentes React.
 * @returns {{ show: (msg: string, toastType?: string) => void }}
 */
export function useToast() {
  const ctx = useContext(ToastContext);
  if (!ctx) throw new Error('useToast must be used within ToastProvider');
  return ctx;
}
