import React from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import DiscordOAuthCallbackHandler from './components/DiscordOAuthCallbackHandler';
import HomePage from './pages/HomePage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import DashboardPage from './pages/DashboardPage';
import TournamentsPage from './pages/TournamentsPage';
import TournamentDetailPage from './pages/TournamentDetailPage';
import LeaderboardPage from './pages/LeaderboardPage';
import TeamsPage from './pages/TeamsPage';
import MyTeamPage from './pages/MyTeamPage';
import AdminPage from './pages/AdminPage';
import BracketPage from './pages/BracketPage';
import PlayerSearchPage from './pages/PlayerSearchPage';
import PlayerProfilePage from './pages/PlayerProfilePage';

/**
 * Espera a que AuthContext termine de restaurar la sesión antes de renderizar rutas.
 * @param {{ children: React.ReactNode }} props - Árbol de rutas hijo.
 * @returns {React.ReactElement}
 */
function BootGate({ children }) {
  const { bootstrapped } = useAuth();
  if (!bootstrapped) {
    return (
      <div className="page-shell" style={{ display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
        <p className="text-gold">Loading…</p>
      </div>
    );
  }
  return children;
}

/**
 * Protege rutas: redirige a login, home o admin según sesión y rol.
 * @param {{ children: React.ReactNode, adminOnly?: boolean }} props - Contenido protegido; `adminOnly` restringe a administradores.
 * @returns {React.ReactElement}
 */
function RequireAuth({ children, adminOnly = false }) {
  const { isLoggedIn, isAdmin } = useAuth();
  if (!isLoggedIn) return <Navigate to="/login" replace />;
  if (adminOnly && !isAdmin) return <Navigate to="/" replace />;
  if (!adminOnly && isAdmin) return <Navigate to="/admin" replace />;
  return children;
}

/**
 * Raíz de la aplicación: providers de auth/toast y definición de rutas.
 * @returns {React.ReactElement}
 */
export default function App() {
  return (
    <AuthProvider>
      <ToastProvider>
        <BootGate>
          <DiscordOAuthCallbackHandler>
          <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/tournaments" element={<TournamentsPage />} />
            <Route path="/tournaments/:id" element={<TournamentDetailPage />} />
            <Route path="/leaderboard" element={<LeaderboardPage />} />
            <Route path="/players" element={<PlayerSearchPage />} />
            <Route path="/players/:id" element={<PlayerProfilePage />} />
            <Route path="/bracket/:tournamentId" element={<BracketPage />} />
            <Route
              path="/dashboard"
              element={
                <RequireAuth>
                  <DashboardPage />
                </RequireAuth>
              }
            />
            <Route
              path="/teams"
              element={
                <RequireAuth>
                  <TeamsPage />
                </RequireAuth>
              }
            />
            <Route
              path="/my-team"
              element={
                <RequireAuth>
                  <MyTeamPage />
                </RequireAuth>
              }
            />
            <Route
              path="/admin"
              element={
                <RequireAuth adminOnly>
                  <AdminPage />
                </RequireAuth>
              }
            />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
          </DiscordOAuthCallbackHandler>
        </BootGate>
      </ToastProvider>
    </AuthProvider>
  );
}
