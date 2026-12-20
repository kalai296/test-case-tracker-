import { test, expect } from "@playwright/test";

test.describe("CPX API health @CPX", () => {
  test("returns product metadata", async ({ request }) => {
    const res = await request.get("/clinical-patient-experience/v1/health");
    await expect(res).toBeOK();
    const body = await res.json();
    expect(body).toMatchObject({
      ok: true,
      product: "clinical-patient-experience",
      specId: "CPX-2026-001",
    });
  });
});