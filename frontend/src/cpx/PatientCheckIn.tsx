import { useCallback, useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { cpxApi, type Session } from "./api";

const DEMO_OTP = "123456";
const DEMO_DOB = "1990-01-15";

export default function PatientCheckIn() {
  const { sessionId } = useParams<{ sessionId: string }>();
  const [session, setSession] = useState<Session | null>(null);
  const [dob, setDob] = useState(DEMO_DOB);
  const [otp, setOtp] = useState(DEMO_OTP);
  const [medication, setMedication] = useState("Metformin 500mg daily");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    if (!sessionId) return;
    setSession(await cpxApi<Session>(`/check-in-sessions/${sessionId}`));
  }, [sessionId]);

  useEffect(() => {
    load().catch((e) => setError(String(e.message)));
  }, [load]);

  const verify = async () => {
    if (!sessionId) return;
    setBusy(true);
    setError(null);
    try {
      setSession(
        await cpxApi<Session>(`/check-in-sessions/${sessionId}/verify`, {
          method: "POST",
          body: JSON.stringify({ dateOfBirth: dob, otp }),
        }),
      );
    } catch (e: any) {
      setError(e.message);
      await load();
    } finally {
      setBusy(false);
    }
  };

  const completeTask = async (taskId: string, payload: string) => {
    if (!sessionId) return;
    setBusy(true);
    setError(null);
    try {
      setSession(
        await cpxApi<Session>(`/check-in-sessions/${sessionId}/tasks/${taskId}`, {
          method: "PATCH",
          body: JSON.stringify({ payload }),
        }),
      );
    } catch (e: any) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  };

  const finish = async () => {
    if (!sessionId) return;
    setBusy(true);
    try {
      setSession(
        await cpxApi<Session>(`/check-in-sessions/${sessionId}/complete`, { method: "POST" }),
      );
    } catch (e: any) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  };

  if (!sessionId) return <p className="empty">Missing session id.</p>;

  return (
    <div className="cpx-page" data-testid="cpx-patient">
      <header className="cpx-header">
        <Link to="/cpx" className="muted">
          ← CPX home
        </Link>
        <h1>Pre-visit check-in</h1>
        <p className="muted">
          Session <code>{sessionId}</code> · Status{" "}
          <strong data-testid="cpx-session-status">{session?.status ?? "…"}</strong>
        </p>
      </header>

      {error && (
        <p className="cpx-alert" role="alert" data-testid="cpx-error">
          {error}
        </p>
      )}

      {session?.status === "INVITED" && (
        <section className="card cpx-card">
          <h2>Verify identity</h2>
          <label className="field">
            Date of birth
            <input
              type="date"
              value={dob}
              onChange={(e) => setDob(e.target.value)}
              data-testid="cpx-dob"
            />
          </label>
          <label className="field">
            One-time code
            <input value={otp} onChange={(e) => setOtp(e.target.value)} data-testid="cpx-otp" />
          </label>
          <button type="button" className="btn primary" disabled={busy} onClick={verify} data-testid="cpx-verify">
            Continue
          </button>
        </section>
      )}

      {session && session.status !== "INVITED" && session.status !== "LOCKED" && (
        <section className="card cpx-card">
          <h2>Check-in tasks</h2>
          <ul className="cpx-task-list">
            {session.tasks.map((t) => (
              <li key={t.taskId} data-testid={`cpx-task-${t.taskId}`}>
                <span>{t.taskType}</span>
                <span className={t.status === "COMPLETE" ? "cpx-done" : "muted"}>{t.status}</span>
              </li>
            ))}
          </ul>

          {session.tasks.find((t) => t.taskType === "DEMOGRAPHICS" && t.status === "PENDING") && (
            <button
              type="button"
              className="btn secondary"
              disabled={busy}
              data-testid="cpx-complete-demographics"
              onClick={() =>
                completeTask(
                  session.tasks.find((t) => t.taskType === "DEMOGRAPHICS")!.taskId,
                  JSON.stringify({ phone: "555-0100" }),
                )
              }
            >
              Save demographics
            </button>
          )}

          {session.tasks.find((t) => t.taskType === "INSURANCE" && t.status === "PENDING") && (
            <button
              type="button"
              className="btn secondary"
              disabled={busy}
              data-testid="cpx-complete-insurance"
              onClick={() =>
                completeTask(
                  session.tasks.find((t) => t.taskType === "INSURANCE")!.taskId,
                  JSON.stringify({ carrier: "Demo Health" }),
                )
              }
            >
              Save insurance
            </button>
          )}

          {session.tasks.find((t) => t.taskType === "MEDICATIONS" && t.status === "PENDING") && (
            <div className="field">
              <label htmlFor="cpx-med">Medications</label>
              <input id="cpx-med" value={medication} onChange={(e) => setMedication(e.target.value)} />
              <button
                type="button"
                className="btn secondary"
                disabled={busy}
                data-testid="cpx-complete-medications"
                onClick={() =>
                  completeTask(
                    session.tasks.find((t) => t.taskType === "MEDICATIONS")!.taskId,
                    JSON.stringify({ entry: medication }),
                  )
                }
              >
                Save medications
              </button>
            </div>
          )}

          {session.tasks.find((t) => t.taskType === "CONSENTS" && t.status === "PENDING") && (
            <button
              type="button"
              className="btn secondary"
              disabled={busy}
              data-testid="cpx-complete-consents"
              onClick={() =>
                completeTask(
                  session.tasks.find((t) => t.taskType === "CONSENTS")!.taskId,
                  JSON.stringify({ signed: true }),
                )
              }
            >
              Sign consents
            </button>
          )}

          {session.status === "READY" ? (
            <p className="cpx-success" data-testid="cpx-ready">
              You are ready for your visit. Thank you!
            </p>
          ) : (
            <button
              type="button"
              className="btn primary"
              disabled={busy}
              onClick={finish}
              data-testid="cpx-finish"
            >
              Submit check-in
            </button>
          )}
        </section>
      )}

      {session?.status === "LOCKED" && (
        <section className="card cpx-card warn">
          <p>Session locked. Please see front desk for help.</p>
        </section>
      )}
    </div>
  );
}