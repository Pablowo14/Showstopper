import React from 'react';
import ReactDOM from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import App from './App';
import { initI18n } from './i18n';
import './styles/global.css';

/**
 * Punto de entrada: inicializa i18n y monta la app en el DOM.
 * @returns {Promise<void>}
 */
async function bootstrap() {
  await initI18n();
  ReactDOM.createRoot(document.getElementById('root')).render(
    <React.StrictMode>
      <BrowserRouter>
        <App />
      </BrowserRouter>
    </React.StrictMode>,
  );
}

bootstrap();
