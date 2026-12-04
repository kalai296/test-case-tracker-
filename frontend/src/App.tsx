import { useEffect, useState } from "react";

const API_BASE = import.meta.env.VITE_API_BASE || "http://localhost:8090";

type Manual = {
  id: string;
  module: string;
  title: string;
  decision: string;
  priority: string;
  sourceWorkbook: string;
};

type Merged = {
  manual: Manual[];
  workbooks: string[];
  merged: boolean;
};

export default function App() {
  const [health, setHealth] = useState<string>("…");
  const [data, setData] = useState<Merged | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    fetch(`${API_BASE}/api/health`)
      .then((r) => r.json())
      .then((j) => setHealth(`OK v${j.apiVersion} (${j.storage})`))
      .catch((e) => setHealth(String(e)));
    fetch(`${API_BASE}/api/tracker/merged`)
      .then((r) => {
        if (!r.ok) throw new Error(r.statusText);
        return r.json();
      })
      .then(setData)
      .catch((e) => setError(String(e)));
  }, []);

  return (
    <div className="app">
      <header>
        <h1>Test Case Tracker</h1>
        <p className="muted">
          Frontend → Load balancer → API Gateway → Tracker API → PostgreSQL + Redis cache
        </p>
        <p>
          API health: <strong>{health}</strong> · Base: <code>{API_BASE}</code>
        </p>
      </header>
      {error && <p className="error">{error}</p>}
      {data && (
        <section>
          <h2>
            Manual TCs ({data.manual.length}) · Workbooks: {data.workbooks.join(", ") || "—"}
          </h2>
          <table>
            <thead>
              <tr>
                <th>S.No</th>
                <th>TC ID</th>
                <th>Module</th>
                <th>Title</th>
                <th>Automation decision</th>
                <th>File</th>
              </tr>
            </thead>
            <tbody>
              {data.manual.map((row, i) => (
                <tr key={`${row.sourceWorkbook}-${row.id}`}>
                  <td>{i + 1}</td>
                  <td>
                    <code>{row.id}</code>
                  </td>
                  <td>{row.module}</td>
                  <td>{row.title}</td>
                  <td>{row.decision || "—"}</td>
                  <td className="muted">{row.sourceWorkbook}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      )}
    </div>
  );
}