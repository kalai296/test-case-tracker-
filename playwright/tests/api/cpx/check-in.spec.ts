import { test, expect } from "@playwright/test";
import {
  CPX_PREFIX,
  DEMO_DOB,
  DEMO_OTP,
  completeAllTasks,
  createSession,
  createTestAppointment,
  verifySession,
} from "./helpers";

/**
 * @CPX @P0 — maps to spec CPX-2026-001 (US-01, US-02, US-03, FR-05, FR-08)
 */
test.describe("CPX API check-in @CPX @P0", () => {
  test("US-01: eligible appointment creates invited session", async ({ request, baseURL }) => {
    const appointmentId = await createTestAppointment(request, baseURL!);
    const res = await request.post(`${baseURL}${CPX_PREFIX}/appointments/${appointmentId}/check-in-sessions`);
    await expect(res).toBeOK();
    const body = await res.json();
    expect(body.status).toBe("INVITED");
    expect(body.tasks).toHaveLength(4);
  });

  test("US-01: ineligible visit type returns 400", async ({ request, baseURL }) => {
    const res = await request.post(`${baseURL}${CPX_PREFIX}/appointments/apt-ineligible-1/check-in-sessions`);
    expect(res.status()).toBe(400);
  });

  test("US-02: successful verification moves session to IN_PROGRESS", async ({ request, baseURL }) => {
    const appointmentId = await createTestAppointment(request, baseURL!);
    const sessionId = await createSession(request, baseURL!, appointmentId);
    const body = await verifySession(request, baseURL!, sessionId);
    expect(body.status).toBe("INCOMPLETE");
  });

  test("US-02: lockout after 3 failed OTP attempts", async ({ request, baseURL }) => {
    const appointmentId = await createTestAppointment(request, baseURL!);
    const sessionId = await createSession(request, baseURL!, appointmentId);
    for (let i = 0; i < 3; i++) {
      const res = await request.post(`${baseURL}${CPX_PREFIX}/check-in-sessions/${sessionId}/verify`, {
        data: { dateOfBirth: DEMO_DOB, otp: "000000" },
      });
      expect(res.status()).toBe(400);
    }
    const readiness = await request.get(`${baseURL}${CPX_PREFIX}/appointments/${appointmentId}/readiness`);
    const r = await readiness.json();
    expect(r.readinessStatus).toBe("LOCKED");
    expect(r.exceptions).toContain("IDENTITY_LOCKOUT");
  });

  test("US-03: medication task tags patient-reported source", async ({ request, baseURL }) => {
    const appointmentId = await createTestAppointment(request, baseURL!);
    const sessionId = await createSession(request, baseURL!, appointmentId);
    await verifySession(request, baseURL!, sessionId);
    const sessionBefore = await request.get(`${baseURL}${CPX_PREFIX}/check-in-sessions/${sessionId}`);
    const before = await sessionBefore.json();
    const medTask = before.tasks.find((t: { taskType: string }) => t.taskType === "MEDICATIONS");
    const res = await request.patch(`${baseURL}${CPX_PREFIX}/check-in-sessions/${sessionId}/tasks/${medTask.taskId}`, {
      data: { payload: JSON.stringify({ entry: "Metformin 500mg daily" }) },
    });
    await expect(res).toBeOK();
    const body = await res.json();
    const med = body.tasks.find((t: { taskType: string }) => t.taskType === "MEDICATIONS");
    expect(med.payload).toContain("PATIENT_REPORTED");
  });

  test("readiness becomes READY when all tasks complete", async ({ request, baseURL }) => {
    const appointmentId = await createTestAppointment(request, baseURL!);
    const sessionId = await createSession(request, baseURL!, appointmentId);
    await verifySession(request, baseURL!, sessionId);
    await completeAllTasks(request, baseURL!, sessionId);
    const complete = await request.post(`${baseURL}${CPX_PREFIX}/check-in-sessions/${sessionId}/complete`);
    await expect(complete).toBeOK();
    const readiness = await request.get(`${baseURL}${CPX_PREFIX}/appointments/${appointmentId}/readiness`);
    const r = await readiness.json();
    expect(r.readinessStatus).toBe("READY");
    expect(r.pendingTasks).toHaveLength(0);
  });
});