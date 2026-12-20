import { APIRequestContext, expect } from "@playwright/test";

export const CPX_PREFIX = "/clinical-patient-experience/v1";

export const DEMO_DOB = "1990-01-15";
export const DEMO_OTP = "123456";

export async function cpxHealthOk(request: APIRequestContext, baseURL: string) {
  const res = await request.get(`${baseURL}${CPX_PREFIX}/health`);
  await expect(res).toBeOK();
  return res.json();
}

export async function createTestAppointment(request: APIRequestContext, baseURL: string) {
  const res = await request.post(`${baseURL}${CPX_PREFIX}/test/appointments`, {
    data: {
      patientId: "P-AUTO",
      patientDob: DEMO_DOB,
      visitType: "OFFICE_FOLLOW_UP",
    },
  });
  await expect(res).toBeOK();
  const body = await res.json();
  return body.appointmentId as string;
}

export async function createSession(request: APIRequestContext, baseURL: string, appointmentId: string) {
  const res = await request.post(`${baseURL}${CPX_PREFIX}/appointments/${appointmentId}/check-in-sessions`);
  await expect(res).toBeOK();
  const body = await res.json();
  return body.sessionId as string;
}

export async function verifySession(request: APIRequestContext, baseURL: string, sessionId: string) {
  const res = await request.post(`${baseURL}${CPX_PREFIX}/check-in-sessions/${sessionId}/verify`, {
    data: { dateOfBirth: DEMO_DOB, otp: DEMO_OTP },
  });
  await expect(res).toBeOK();
  return res.json();
}

export async function completeAllTasks(request: APIRequestContext, baseURL: string, sessionId: string) {
  const sessionRes = await request.get(`${baseURL}${CPX_PREFIX}/check-in-sessions/${sessionId}`);
  await expect(sessionRes).toBeOK();
  const session = await sessionRes.json();
  for (const task of session.tasks as { taskId: string; status: string }[]) {
    if (task.status === "COMPLETE") continue;
    const res = await request.patch(`${baseURL}${CPX_PREFIX}/check-in-sessions/${sessionId}/tasks/${task.taskId}`, {
      data: { payload: JSON.stringify({ demo: true, taskId: task.taskId }) },
    });
    await expect(res).toBeOK();
  }
}