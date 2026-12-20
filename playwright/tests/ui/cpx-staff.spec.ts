import { test, expect } from "@playwright/test";
import {
  completeAllTasks,
  createSession,
  createTestAppointment,
  verifySession,
} from "../api/cpx/helpers";

const cpxBase = process.env.CPX_API_BASE_URL ?? process.env.API_BASE_URL ?? "http://localhost:8082";

test.describe("CPX staff UI @CPX", () => {
  test("shows appointment readiness in queue", async ({ page, request }) => {
    const appointmentId = await createTestAppointment(request, cpxBase);
    const sessionId = await createSession(request, cpxBase, appointmentId);
    await verifySession(request, cpxBase, sessionId);
    await completeAllTasks(request, cpxBase, sessionId);
    await request.post(`${cpxBase}/clinical-patient-experience/v1/check-in-sessions/${sessionId}/complete`);

    await page.goto("/cpx/staff");
    await expect(page.getByTestId("cpx-staff")).toBeVisible();
    const row = page.getByTestId(`cpx-readiness-${appointmentId}`);
    await expect(row).toBeVisible();
    await expect(row.getByTestId("cpx-readiness-status")).toHaveText("READY");
  });
});