import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { cpxApi, type Session } from "./api";

export default function CpxHome() {
  const nav = useNavigate();
  const [appointmentId, setAppointmentId] = useState("apt-demo-1");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const start = async () => {
    setBusy(true);
    setError(null);
    try {
      const session = await cpxApi<Session>(`/appointments/${appointmentId}/check-in-sessions`, {
        method: "POST",
      });
      nav(`/cpx/check-in/${session.sessionId}`);
    } catch (e: any) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="cpx-page" data-testid="cpx-home">
      <header className="cpx-header">
        <Link to="/" className="muted">
          ← Test Case Tracker
        </Link>
        <h1>Clinical Patient Experience</h1>
        <p className="muted">Spec CPX-2026-001 — pre-visit digital check-in (demo).</p>
      </header>

      <section className="card cpx-card">
        <h2>Patient</h2>
        <label className="field">
          Appointment ID
          <input
            value={appointmentId}
            onChange={(e) => setAppointmentId(e.target.value)}
            data-testid="cpx-appointment-id"
          />
        </label>
        {error && (
          <p className="cpx-alert" role="alert">
            {error}
          </p>
        )}
        <button type="button" className="btn primary" disabled={busy} onClick={start} data-testid="cpx-start">
          Start check-in
        </button>
        <p className="muted" style={{ marginTop: "1rem" }}>
          Demo patient DOB <code>1990-01-15</code>, OTP <code>123456</code>.
        </p>
      </section>

      <section className="card cpx-card">
        <h2>Staff</h2>
        <Link className="btn secondary" to="/cpx/staff" data-testid="cpx-staff-link">
          Open readiness queue
        </Link>
      </section>
    </div>
  );
}