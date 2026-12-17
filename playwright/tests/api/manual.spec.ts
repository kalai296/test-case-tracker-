import { test, expect } from "@playwright/test";

test.describe("API POST /api/manual", () => {
  test("creates a manual test case in the default workbook", async ({ request }) => {
    const meta = await request.get("/api/meta");
    await expect(meta).toBeOK();
    const { defaultWorkbook } = await meta.json();
    expect(typeof defaultWorkbook).toBe("string");

    const tcId = `PW-${Date.now()}`;
    const title = "Playwright API smoke — manual row";

    const response = await request.post("/api/manual", {
      data: {
        workbook: defaultWorkbook,
        tcId,
        title,
        module: "Playwright | API",
        decision: "Candidate",
      },
    });

    expect(response.status()).toBe(201);

    const body = await response.json();
    expect(body).toMatchObject({
      tcId,
      title,
      module: "Playwright | API",
    });
    expect(typeof body.id).toBe("number");
  });
});