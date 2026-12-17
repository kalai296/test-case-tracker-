import { test, expect } from "@playwright/test";

test.describe("API /api/health", () => {
  test("returns healthy status and product metadata", async ({ request }) => {
    const response = await request.get("/api/health");
    await expect(response).toBeOK();

    const body = await response.json();
    expect(body).toMatchObject({
      ok: true,
      product: "test-case-tracker",
    });
    expect(["mysql", "postgresql"]).toContain(body.storage);
    expect(typeof body.apiVersion).toBe("number");
    expect(Array.isArray(body.features)).toBe(true);
  });
});