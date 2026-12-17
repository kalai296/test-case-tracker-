import { test, expect } from "@playwright/test";

test.describe("API /api/meta", () => {
  test("returns taxonomy and workbook defaults", async ({ request }) => {
    const response = await request.get("/api/meta");
    await expect(response).toBeOK();

    const body = await response.json();
    expect(Array.isArray(body.apps)).toBe(true);
    expect(body.apps.length).toBeGreaterThan(0);
    expect(body.apps[0]).toMatchObject({
      code: expect.any(String),
      label: expect.any(String),
    });
    expect(body).toMatchObject({
      subCategories: expect.arrayContaining(["Feature"]),
      priorities: expect.arrayContaining(["High", "Medium", "Low"]),
    });
    expect(typeof body.defaultWorkbook).toBe("string");
    expect(Array.isArray(body.workbooks)).toBe(true);
  });
});