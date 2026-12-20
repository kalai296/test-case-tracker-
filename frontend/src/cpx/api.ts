const CPX_BASE =
  import.meta.env.VITE_CPX_API_BASE ??
  (import.meta.env.DEV ? "" : "http://localhost:8082");

const PREFIX = "/clinical-patient-experience/v1";

export async function cpxApi<T>(path: string, opts: RequestInit = {}): Promise<T> {
  const res = await fetch(`${CPX_BASE}${PREFIX}${path}`, {
    ...opts,
    headers: {
      "Content-Type": "application/json",
      ...(opts.headers || {}),
    },
  });
  if (!res.ok) {
    let detail = res.statusText;
    try {
      const j = await res.json();
      detail = j.detail ?? j.title ?? detail;
    } catch {
      /* ignore */
    }
    throw new Error(detail);
  }
  return res.json();
}

export type TaskView = { taskId: string; taskType: string; status: string; payload?: string };

export type Session = {
  sessionId: string;
  appointmentId: string;
  patientId: string;
  status: string;
  tasks: TaskView[];
  lastUpdatedAt: string;
};

export type Readiness = {
  appointmentId: string;
  readinessStatus: string;
  completedTasks: string[];
  pendingTasks: string[];
  exceptions: string[];
  lastUpdatedAt: string | null;
};