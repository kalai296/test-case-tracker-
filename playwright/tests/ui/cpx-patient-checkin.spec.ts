import { test, expect } from "@playwright/test";
import { CPX_PREFIX, createSession, createTestAppointment } from "../api/cpx/helpers";

const cpxBase = process.env.CPX_API_BASE_URL ?? process.env.API_BASE_URL ?? "http://localhost:8082";

/**
 * @CPX @P0 UI — patient happy path (spec US-01 / US-02)
 */
test.describe("CPX patient UI @CPX @P0", () => {
  test("completes check-in from home through ready state", async ({ page, request }) => {
    const appointmentId = await createTestAppointment(request, cpxBase);
    const sessionId = await createSession(request, cpxBase, appointmentId);

    await page.goto("/cpx");
    await expect(page.getByTestId("cpx-home")).toBeVisible();

    await page.goto(`/cpx/check-in/${sessionId}`);
    await expect(page.getByTestId("cpx-session-status")).toHaveText("INVITED");

    await page.getByTestId("cpx-verify").click();
    await expect(page.getByTestId("cpx-session-status")).toHaveText(/INCOMPLETE|IN_PROGRESS/);

    await page.getByTestId("cpx-complete-demographics").click();
    await page.getByTestId("cpx-complete-insurance").click();
    await page.getByTestId("cpx-complete-medications").click();
    await page.getByTestId("cpx-complete-consents").click();
    await page.getByTestId("cpx-finish").click();

    await expect(page.getByTestId("cpx-ready")).toBeVisible();
    await expect(page.getByTestId("cpx-session-status")).toHaveText("READY");

    const readiness = await request.get(`${cpxBase}${CPX_PREFIX}/appointments/${appointmentId}/readiness`);
    const body = await readiness.json();
    expect(body.readinessStatus).toBe("READY");
  });
});