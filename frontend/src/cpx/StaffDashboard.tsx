import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { cpxApi, type Readiness } from "./api";

export default function StaffDashboard() {
  const [rows, setRows] = useState<Readiness[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    cpxApi<Readiness[]>("/staff/readiness-queue")
      .then(setRows)
      .catch((e) => setError(String(e.message)));
  }, []);

  return (
    <div className="cpx-page" data-testid="cpx-staff">
      <header className="cpx-header">
        <Link to="/cpx" className="muted">
          ← CPX home
        </Link>
        <h1>Staff readiness queue</h1>
        <p className="muted">Exception flags and task completion (minimum necessary view).</p>
      </header>

      {error && <p className="cpx-alert">{error}</p>}

      <main className="card table-wrap">
        <table>
          <thead>
            <tr>
              <th>Appointment</th>
              <th>Status</th>
              <th>Completed</th>
              <th>Pending</th>
              <th>Exceptions</th>
            </tr>
          </thead>
          <tbody>
            {rows.length === 0 ? (
              <tr>
                <td colSpan={5} className="empty">
                  No active check-in sessions.
                </td>
              </tr>
            ) : (
              rows.map((r) => (
                <tr key={r.appointmentId} data-testid={`cpx-readiness-${r.appointmentId}`}>
                  <td>
                    <code>{r.appointmentId}</code>
                  </td>
                  <td>
                    <strong data-testid="cpx-readiness-status">{r.readinessStatus}</strong>
                  </td>
                  <td>{r.completedTasks.join(", ") || "—"}</td>
                  <td>{r.pendingTasks.join(", ") || "—"}</td>
                  <td>{r.exceptions.join(", ") || "—"}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </main>
    </div>
  );
}