import { Outlet } from "react-router-dom";
import AppSidebar from "./AppSidebar.jsx";

export default function AppShell({ user, setUser, theme, setTheme, onLogout }) {
  return (
    <div className="app-shell">
      <AppSidebar onLogout={onLogout} />

      <div className="app-shell-main">
        <header className="app-shell-header">
          <div>
            <h1>Hybrid Syntactic-Semantic Plagiarism Detector</h1>
            <p className="subtitle">
              Combines Winnowing fingerprint matching with sentence-embedding similarity.
            </p>
          </div>
          <div className="header-controls">
            <span className="account-pill">{user.displayName}</span>
          </div>
        </header>

        <main className="app-shell-content">
          <Outlet context={{ user, setUser, theme, setTheme, onLogout }} />
        </main>
      </div>
    </div>
  );
}
