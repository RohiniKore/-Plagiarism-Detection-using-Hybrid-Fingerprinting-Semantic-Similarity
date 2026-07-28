import { useState } from "react";
import { useOutletContext } from "react-router-dom";
import { updateProfile } from "../api.js";

export default function ProfilePage() {
  const { user, setUser } = useOutletContext();
  const [displayName, setDisplayName] = useState(user.displayName);
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  const memberSince = user.createdAt
    ? new Date(user.createdAt).toLocaleDateString(undefined, { year: "numeric", month: "long" })
    : null;

  async function handleSubmit(e) {
    e.preventDefault();
    setError(null);
    setNotice(null);
    setBusy(true);
    try {
      const updated = await updateProfile(displayName);
      setUser(updated);
      setNotice("Profile updated.");
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="page-container">
      <h2>Profile</h2>

      <section className="settings-section">
        <div className="settings-row">
          <span>Email</span>
          <span className="empty-state">{user.email}</span>
        </div>
        {memberSince && (
          <div className="settings-row">
            <span>Member since</span>
            <span className="empty-state">{memberSince}</span>
          </div>
        )}
      </section>

      <section className="settings-section">
        <h3>Display name</h3>
        <form onSubmit={handleSubmit} className="auth-form">
          <label>
            Display name
            <input value={displayName} onChange={(e) => setDisplayName(e.target.value)} required />
          </label>
          {error && <p className="error">{error}</p>}
          {notice && <p className="auth-notice">{notice}</p>}
          <button type="submit" disabled={busy}>
            {busy ? "Saving..." : "Save"}
          </button>
        </form>
      </section>
    </div>
  );
}
