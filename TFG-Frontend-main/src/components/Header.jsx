import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../context/AuthContext';
import { getAppLanguage, setAppLanguage } from '../i18n';
import authService from '../services/authService';
import './Header.css';

const NAV_ITEMS = [
  { labelKey: 'nav.home', path: '/', always: true, hideWhenLoggedIn: true },
  { labelKey: 'nav.tournaments', path: '/tournaments', always: true },
  { labelKey: 'nav.leaderboard', path: '/leaderboard', always: true },
  { labelKey: 'nav.playerSearch', path: '/players', always: true },
  { labelKey: 'nav.teams', path: '/teams', authOnly: true, hideForAdmin: true },
  { labelKey: 'nav.dashboard', path: '/dashboard', authOnly: true, hideForAdmin: true },
  { labelKey: 'nav.admin', path: '/admin', adminOnly: true },
];

/**
 * Cabecera de la app con marca, selector de idioma, acciones de auth y navegación lateral opcional.
 * @returns {JSX.Element}
 */
export default function Header() {
  const navigate = useNavigate();
  const { isLoggedIn, isAdmin, logout } = useAuth();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const { t, i18n } = useTranslation();

  const showSidebar = isLoggedIn && !isAdmin;
  const currentLng = (i18n.language || getAppLanguage() || 'es').toLowerCase().startsWith('en') ? 'en' : 'es';
  const currentFlag = currentLng === 'es' ? '🇪🇸' : '🇬🇧';

  /**
   * Alterna entre español e inglés y persiste la preferencia.
   * @returns {Promise<void>}
   */
  const toggleLanguage = async () => {
    await setAppLanguage(currentLng === 'es' ? 'en' : 'es');
  };

  /**
   * Cierra sesión local/remota y vuelve a la home.
   * @returns {Promise<void>}
   */
  const handleLogout = async () => {
    setSidebarOpen(false);
    await logout();
    await authService.logout();
    navigate('/', { replace: true });
  };

  const visibleItems = NAV_ITEMS.filter((i) => {
    if (i.hideWhenLoggedIn && isLoggedIn) return false;
    if (i.always) return true;
    if (i.adminOnly) return isLoggedIn && isAdmin;
    if (i.authOnly) return isLoggedIn && !(i.hideForAdmin && isAdmin);
    return false;
  });

  const brandTo = isLoggedIn ? (isAdmin ? '/admin' : '/dashboard') : '/';

  return (
    <>
      <header className="app-header">
        <div className="app-header__left">
          {showSidebar && (
            <button type="button" className="hamburger" onClick={() => setSidebarOpen(true)} aria-label="Menu">
              <span />
              <span />
              <span />
            </button>
          )}
          <Link to={brandTo} className="brand">
            <img src="/assets/Logo.png" alt="" className="brand__logo" />
            <span className="brand__text">
              SHOW<span className="brand__gold">STOPPER</span>
            </span>
          </Link>
        </div>

        <div className="app-header__right">
          <button type="button" className="lang-btn" onClick={toggleLanguage}>
            {currentFlag} {currentLng.toUpperCase()}
          </button>
          {!isLoggedIn && (
            <Link to="/login" className="login-btn">
              {t('common.login')}
            </Link>
          )}
          {isLoggedIn && (
            <button type="button" className="logout-btn" onClick={handleLogout}>
              {t('common.logout')}
            </button>
          )}
        </div>
      </header>

      {showSidebar && sidebarOpen && (
        <div className="sidebar-overlay" role="presentation">
          <aside className="sidebar">
            <div className="sidebar__header">
              <img src="/assets/Logo.png" alt="" className="sidebar__logo" />
              <span className="sidebar__brand">
                SHOW<span className="brand__gold">STOPPER</span>
              </span>
              <button type="button" className="sidebar__close" onClick={() => setSidebarOpen(false)}>
                X
              </button>
            </div>
            <hr className="sidebar__divider" />
            <nav className="sidebar__nav">
              {visibleItems.map((item) => (
                <Link
                  key={item.path}
                  to={item.path}
                  className={`sidebar__link ${item.adminOnly ? 'sidebar__link--admin' : ''}`}
                  onClick={() => setSidebarOpen(false)}
                >
                  {t(item.labelKey)}
                </Link>
              ))}
            </nav>
            <hr className="sidebar__divider" />
            <button type="button" className="sidebar__logout" onClick={handleLogout}>
              {t('common.closeSession')}
            </button>
          </aside>
          <button type="button" className="sidebar-backdrop" onClick={() => setSidebarOpen(false)} aria-label="Close" />
        </div>
      )}
    </>
  );
}
