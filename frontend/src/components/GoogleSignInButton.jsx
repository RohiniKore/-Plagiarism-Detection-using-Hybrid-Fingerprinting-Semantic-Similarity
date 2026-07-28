import { useEffect, useRef } from "react";
import { googleSignIn } from "../api.js";

const CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID;

export default function GoogleSignInButton({ onAuthenticated, onError }) {
  const buttonRef = useRef(null);

  useEffect(() => {
    if (!CLIENT_ID || !window.google?.accounts?.id || !buttonRef.current) return;

    window.google.accounts.id.initialize({
      client_id: CLIENT_ID,
      callback: async (response) => {
        try {
          const user = await googleSignIn(response.credential);
          onAuthenticated(user);
        } catch (e) {
          onError(e.message);
        }
      },
    });
    window.google.accounts.id.renderButton(buttonRef.current, { theme: "outline", size: "large" });
  }, []);

  if (!CLIENT_ID) {
    return <p className="google-signin-note">Google sign-in not configured yet.</p>;
  }

  return <div ref={buttonRef} className="google-signin-button" />;
}
