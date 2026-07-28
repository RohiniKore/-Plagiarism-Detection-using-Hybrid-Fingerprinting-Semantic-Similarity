import { useState } from "react";
import GoogleSignInButton from "./GoogleSignInButton.jsx";
import { signup, login, forgotPassword, resetPassword } from "../api.js";

function initialMode() {
  const params = new URLSearchParams(window.location.search);
  return params.get("resetToken") ? "reset" : "login";
}

function initialResetToken() {
  return new URLSearchParams(window.location.search).get("resetToken") || "";
}

export default function AuthGate({ onAuthenticated }) {
  const [mode, setMode] = useState(initialMode);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [displayName, setDisplayName] = useState("");
  const [resetToken, setResetToken] = useState(initialResetToken);
  const [newPassword, setNewPassword] = useState("");
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  function clearResetTokenFromUrl() {
    const url = new URL(window.location.href);
    url.searchParams.delete("resetToken");
    window.history.replaceState({}, "", url);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError(null);
    setNotice(null);
    setBusy(true);
    try {
      if (mode === "login") {
        onAuthenticated(await login(email, password));
      } else if (mode === "signup") {
        onAuthenticated(await signup(email, password, displayName));
      } else if (mode === "forgot") {
        const response = await forgotPassword(email);
        setNotice(
          response.resetLink
            ? `${response.message} Dev-mode link: ${response.resetLink}`
            : response.message
        );
      } else if (mode === "reset") {
        await resetPassword(resetToken, newPassword);
        clearResetTokenFromUrl();
        setMode("login");
        setNotice("Password updated. You can now log in.");
      }
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="auth-gate">
      <div className="auth-card">
        <h1>Hybrid Syntactic-Semantic Plagiarism Detector</h1>
        <p className="subtitle">Sign in to upload and compare documents.</p>

        <form onSubmit={handleSubmit} className="auth-form">
          {mode === "signup" && (
            <label>
              Display name
              <input value={displayName} onChange={(e) => setDisplayName(e.target.value)} required />
            </label>
          )}

          {mode !== "reset" && (
            <label>
              Email
              <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
            </label>
          )}

          {(mode === "login" || mode === "signup") && (
            <label>
              Password
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                minLength={8}
                required
              />
            </label>
          )}

          {mode === "reset" && (
            <>
              <label>
                Reset token
                <input value={resetToken} onChange={(e) => setResetToken(e.target.value)} required />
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
            </>
          )}

          {error && <p className="error">{error}</p>}
          {notice && <p className="auth-notice">{notice}</p>}

          <button type="submit" disabled={busy}>
            {mode === "login" && "Log in"}
            {mode === "signup" && "Sign up"}
            {mode === "forgot" && "Send reset link"}
            {mode === "reset" && "Set new password"}
          </button>
        </form>

        {mode === "login" && (
          <>
            <GoogleSignInButton onAuthenticated={onAuthenticated} onError={setError} />
            <p className="auth-links">
              <button type="button" className="link-button" onClick={() => setMode("forgot")}>
                Forgot password?
              </button>
              {" · "}
              <button type="button" className="link-button" onClick={() => setMode("signup")}>
                Create an account
              </button>
            </p>
          </>
        )}

        {(mode === "signup" || mode === "forgot" || mode === "reset") && (
          <p className="auth-links">
            <button type="button" className="link-button" onClick={() => setMode("login")}>
              Back to log in
            </button>
          </p>
        )}
      </div>
    </div>
  );
}
