import { useState, type FormEvent } from "react";
import { useNavigate } from "react-router-dom";
import { Theme, Tile, Stack, TextInput, PasswordInput, Button, InlineNotification } from "@carbon/react";
import { useAuth } from "../auth/AuthContext";
import { ApiError } from "../api/client";

export function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await login(username, password);
      navigate("/patients");
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "login failed");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <Theme theme="g10" className="mini-hie-theme">
      <div style={{ display: "flex", justifyContent: "center", paddingTop: "10vh" }}>
        <Tile style={{ width: "24rem" }}>
          <h2 style={{ marginBottom: "0.25rem" }}>mini-hie</h2>
          <p style={{ marginBottom: "1rem" }}>Mini Health Information Exchange</p>
          <p style={{ fontSize: "0.8rem", color: "var(--cds-text-secondary)", marginBottom: "1.5rem" }}>
            Demo accounts (password <code>password123</code>): <code>clinician.kampala</code>, <code>clinician.entebbe</code>,{" "}
            <code>records.officer</code>, <code>admin</code>.
          </p>
          <form onSubmit={handleSubmit}>
            <Stack gap={6}>
              <TextInput
                id="username"
                labelText="Username"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                autoFocus
              />
              <PasswordInput
                id="password"
                labelText="Password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
              {error && <InlineNotification kind="error" title="Sign in failed" subtitle={error} lowContrast hideCloseButton />}
              <Button type="submit" disabled={submitting}>
                {submitting ? "Signing in..." : "Sign in"}
              </Button>
            </Stack>
          </form>
        </Tile>
      </div>
    </Theme>
  );
}
