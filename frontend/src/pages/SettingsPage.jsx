import { useState } from "react";
import { useOutletContext } from "react-router-dom";
import { changePassword } from "../api.js";

function getDefaultAlpha() {
  const stored = localStorage.getItem("defaultAlpha");
  return stored !== null ? parseFloat(stored) : 0.5;
}

export default function SettingsPage() {
  const { theme, setTheme } = useOutletContext();
  const [defaultAlpha, setDefaultAlpha] = useState(getDefaultAlpha);

  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [passwordError, setPasswordError] = useState(null);
  const [passwordNotice, setPasswordNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  function handleAlphaChange(value) {
    setDefaultAlpha(value);
    localStorage.setItem("defaultAlpha", String(value));
  }

  async function handlePasswordSubmit(e) {
    e.preventDefault();
    setPasswordError(null);
    setPasswordNotice(null);
    setBusy(true);
    try {
      await changePassword(currentPassword, newPassword);
      setPasswordNotice("Password updated.");
      setCurrentPassword("");
      setNewPassword("");
    } catch (err) {
      setPasswordError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="page-container">
      <h2>Settings</h2>

      <section className="settings-section">
        <h3>Appearance</h3>
        <div className="settings-row">
          <span>Theme</span>
          <button className="theme-toggle" onClick={() => setTheme(theme === "dark" ? "light" : "dark")}>
            {theme === "dark" ? "☀ Light mode" : "🌙 Dark mode"}
          </button>
        </div>
      </section>

      <section className="settings-section">
        <h3>Comparison defaults</h3>
        <div className="alpha-control">
          <label htmlFor="default-alpha">
            Default hybrid weight α = {defaultAlpha.toFixed(2)} (1.0 = syntactic only, 0.0 = semantic only)
          </label>
          <input
            id="default-alpha"
            type="range"
            min="0"
            max="1"
            step="0.05"
            value={defaultAlpha}
            onChange={(e) => handleAlphaChange(parseFloat(e.target.value))}
          />
        </div>
      </section>

      <section className="settings-section">
        <h3>Change password</h3>
        <form onSubmit={handlePasswordSubmit} className="auth-form">
          <label>
            Current password
            <input
              type="password"
              value={currentPassword}
              onChange={(e) => setCurrentPassword(e.target.value)}
              required
            />
          </label>
          <label>
            New password
            <input
              type="password"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              minLength={8}
              required
            />
          </label>
          {passwordError && <p className="error">{passwordError}</p>}
          {passwordNotice && <p className="auth-notice">{passwordNotice}</p>}
          <button type="submit" disabled={busy}>
            {busy ? "Updating..." : "Update password"}
          </button>
        </form>
      </section>
    </div>
  );
}
