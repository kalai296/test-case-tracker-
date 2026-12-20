import http from "k6/http";
import { check, sleep } from "k6";

const CPX_BASE = __ENV.CPX_API_BASE_URL || "http://localhost:8082";
const PREFIX = `${CPX_BASE}/clinical-patient-experience/v1`;

export const options = {
  scenarios: {
    readiness_read: {
      executor: "constant-vus",
      vus: 10,
      duration: "30s",
    },
  },
  thresholds: {
    http_req_duration: ["p(95)<500"],
    http_req_failed: ["rate<0.01"],
  },
};

export function setup() {
  const appt = http.post(
    `${PREFIX}/test/appointments`,
    JSON.stringify({
      patientId: "P-PERF",
      patientDob: "1990-01-15",
      visitType: "OFFICE_FOLLOW_UP",
    }),
    { headers: { "Content-Type": "application/json" } },
  );
  check(appt, { "create appointment": (r) => r.status === 200 });
  const appointmentId = appt.json("appointmentId");

  const session = http.post(`${PREFIX}/appointments/${appointmentId}/check-in-sessions`);
  check(session, { "create session": (r) => r.status === 200 });
  return { appointmentId };
}

export default function (data) {
  const res = http.get(`${PREFIX}/appointments/${data.appointmentId}/readiness`);
  check(res, {
    "status 200": (r) => r.status === 200,
    "has readinessStatus": (r) => r.json("readinessStatus") !== undefined,
  });
  sleep(0.2);
}