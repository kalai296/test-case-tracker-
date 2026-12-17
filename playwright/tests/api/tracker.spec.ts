import { test, expect } from "@playwright/test";

test.describe("API tracker endpoints", () => {
  test("GET /api/workbooks lists workbooks", async ({ request }) => {
    const response = await request.get("/api/workbooks");
    await expect(response).toBeOK();

    const body = await response.json();
    expect(Array.isArray(body.workbooks)).toBe(true);
    expect(typeof body.defaultWorkbook).toBe("string");
  });

  test("GET /api/tracker/merged returns merged tracker shape", async ({ request }) => {
    const response = await request.get("/api/tracker/merged");
    await expect(response).toBeOK();

    const body = await response.json();
    expect(body).toMatchObject({
      manual: expect.any(Array),
      automated: expect.any(Array),
      mapping: expect.any(Array),
      workbooks: expect.any(Array),
    });
  });

  test("GET /api/tracker/rows supports pagination", async ({ request }) => {
    const response = await request.get("/api/tracker/rows", {
      params: { tab: "manual", page: "1", size: "10" },
    });
    await expect(response).toBeOK();

    const body = await response.json();
    expect(body).toMatchObject({
      items: expect.any(Array),
      page: 1,
      size: 10,
      totalItems: expect.any(Number),
    });
  });
});