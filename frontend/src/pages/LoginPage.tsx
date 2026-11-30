import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { extractErrorMessage, SESSION_EXPIRED_KEY } from "../api/client";
import type { OrganizationChoice } from "../api/types";
import { useAuth } from "../context/AuthContext";
import { AuthShowcase } from "../components/AuthShowcase";
import { PasswordInput } from "../components/PasswordInput";
import frisLogoNavy from "../assets/fris-logo-navy.png";

export function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [organizationChoices, setOrganizationChoices] = useState<OrganizationChoice[] | null>(null);
  const [sessionExpired] = useState(() => {
    const expired = sessionStorage.getItem(SESSION_EXPIRED_KEY) === "1";
    if (expired) sessionStorage.removeItem(SESSION_EXPIRED_KEY);
    return expired;
  });

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const choices = await login({ email, password });
      if (choices) {
        setOrganizationChoices(choices);
        return;
      }
      navigate("/dashboard");
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  }

  async function handleChooseOrganization(organizationId: string) {
    setError(null);
    setSubmitting(true);
    try {
      await login({ email, password, organizationId });
      navigate("/dashboard");
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  }

  if (organizationChoices) {
    return (
      <div className="auth-page">
        <AuthShowcase />
        <div className="auth-form-panel">
          <div className="auth-card">
            <img src={frisLogoNavy} alt="First Registrars" className="auth-logo" />
            <p className="auth-eyebrow">BE-GEMS</p>
            <h1>Choose your organisation</h1>
            <p className="auth-subtitle">This email is used in more than one organisation. Which one is this?</p>

            {error && <p className="form-error">{error}</p>}

            <div className="simple-list">
              {organizationChoices.map((choice) => (
                <button
                  key={choice.organizationId}
                  type="button"
                  className="secondary"
                  style={{ width: "100%", marginBottom: "8px" }}
                  disabled={submitting}
                  onClick={() => handleChooseOrganization(choice.organizationId)}
                >
                  {choice.organizationName}
                </button>
              ))}
            </div>

            <button type="button" className="link-button" onClick={() => setOrganizationChoices(null)}>
              Back
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="auth-page">
      <AuthShowcase />
      <div className="auth-form-panel">
        <form className="auth-card" onSubmit={handleSubmit}>
          <img src={frisLogoNavy} alt="First Registrars" className="auth-logo" />
          <p className="auth-eyebrow">BE-GEMS</p>
          <h1>Welcome back</h1>
          <p className="auth-subtitle">Please sign in to your organisation's workspace.</p>

          {sessionExpired && <p className="session-notice">Your session has expired. Please sign in again.</p>}

          <label>
            Email address
            <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
          </label>
          <label>
            Password
            <PasswordInput value={password} onChange={setPassword} required autoComplete="current-password" />
          </label>

          {error && <p className="form-error">{error}</p>}

          <button type="submit" disabled={submitting} style={{ width: "100%" }}>
            {submitting ? "Signing in..." : "Sign in"}
          </button>

          <p className="auth-footer">
            Setting up a new organisation? <Link to="/signup">Create one &rarr;</Link>
          </p>
        </form>
      </div>
    </div>
  );
}
