import { test, expect } from "@playwright/test";

test.describe("Test Case Tracker UI", () => {
  test("home page loads and shows main heading", async ({ page }) => {
    await page.goto("/");
    await expect(page).toHaveTitle(/Test Case Tracker/i);
    await expect(page.getByRole("heading", { name: "Test Case Tracker", level: 1 })).toBeVisible();
  });

  test("manual tab is available after data loads", async ({ page }) => {
    await page.goto("/");
    const manualTab = page.locator("nav.tabs").getByRole("button", { name: "Manual TCs", exact: true });
    await expect(manualTab).toBeVisible({ timeout: 30_000 });
    await manualTab.click();
    await expect(manualTab).toHaveClass(/active/);
  });

  test("manual tab is available after data loads1", async ({ page }) => {
    await page.goto("/");
    const manualTab = page.locator("nav.tabs").getByRole("button", { name: "Manual TCs", exact: true });
    await expect(manualTab).toBeVisible({ timeout: 30_000 });
    await manualTab.click();
    await expect(manualTab).toHaveClass(/active/);
  });
});