import { test, expect } from "@playwright/test";

/**
 * End-to-end UI walkthrough for demos: navigation, clicks, form input, dialog, pagination.
 * Run: ./pw.sh test tests/ui/demo-flow.spec.ts --project=ui
 * Debug: ./debug-demo.sh
 */
test.describe("Demo — UI automation showcase", () => {
  test("browse tracker with tabs, tree filters, search, dialog, and pager", async ({ page }) => {
    test.setTimeout(90_000);

    const tabs = page.locator("nav.tabs");
    const tree = page.getByRole("complementary", { name: "Apps and flows" });
    const search = page.getByRole("searchbox");

    await test.step("Land on home page", async () => {
      await page.goto("/");
      await expect(page).toHaveTitle(/Test Case Tracker/i);
      await expect(page.getByRole("heading", { name: "Test Case Tracker", level: 1 })).toBeVisible();
    });

    await test.step("Wait for workbook list to load", async () => {
      await expect(page.locator(".wb-panel").getByText("Workbooks", { exact: true })).toBeVisible({
        timeout: 30_000,
      });
    });

    await test.step("Toggle workbook panel visibility", async () => {
      const toggle = page.getByRole("button", { name: /Hide list|Show list/ });
      const labelBefore = await toggle.textContent();
      await toggle.click();
      await expect(toggle).not.toHaveText(labelBefore ?? "");
      await toggle.click();
    });

    await test.step("Switch data tabs (Manual → Automated → Mapping)", async () => {
      const automated = tabs.getByRole("button", { name: "Automated Tests", exact: true });
      const mapping = tabs.getByRole("button", { name: "Mapping", exact: true });
      const manual = tabs.getByRole("button", { name: "Manual TCs", exact: true });

      await automated.click();
      await expect(automated).toHaveClass(/active/);

      await mapping.click();
      await expect(mapping).toHaveClass(/active/);

      await manual.click();
      await expect(manual).toHaveClass(/active/);
    });

    await test.step("Filter via coverage tree", async () => {
      await tree.getByRole("button", { name: "All apps" }).click();
      await expect(tree.getByRole("button", { name: "All apps" })).toHaveClass(/active/);

      const appPick = tree.locator("button.tree-pick").filter({ hasNotText: "All apps" }).first();
      if (await appPick.isVisible()) {
        await appPick.click();
        await expect(appPick).toHaveClass(/active/);
        await tree.getByRole("button", { name: "All apps" }).click();
      }
    });

    await test.step("Search and clear", async () => {
      await search.fill("TC");
      await expect(search).toHaveValue("TC");
      await search.clear();
      await expect(search).toHaveValue("");
    });

    await test.step("Click stat cards to filter the table", async () => {
      const automatedStat = page.getByRole("button", { name: /Automated \(filtered\)/ });
      await automatedStat.click();
      await expect(automatedStat).toHaveClass(/active/);

      const manualStat = page.getByRole("button", { name: /Manual TCs \(filtered\)/ });
      await manualStat.click();
      await expect(manualStat).toHaveClass(/active/);
    });

    await test.step("Change workbook view from header dropdown", async () => {
      const select = page.locator("#workbook-select");
      const options = select.locator("option");
      const count = await options.count();
      if (count > 1) {
        const secondValue = await options.nth(1).getAttribute("value");
        if (secondValue) {
          await select.selectOption(secondValue);
          await expect(select).toHaveValue(secondValue);
        }
        await select.selectOption({ label: "All workbooks (merged)" });
      }
    });

    await test.step("Open add-row dialog and close without saving", async () => {
      await tabs.getByRole("button", { name: "+ Add row" }).click();
      const dialog = page.locator("#editor");
      await expect(dialog).toBeVisible();
      await expect(dialog.getByRole("heading", { name: /New manual TC/ })).toBeVisible();
      await dialog.getByRole("button", { name: "Close" }).click();
      await expect(dialog).not.toBeVisible();
    });

    await test.step("Reload data from API", async () => {
      await page.getByRole("button", { name: "Reload" }).click();
      await expect(page.locator(".wb-panel").getByText("Workbooks", { exact: true })).toBeVisible();
    });

    await test.step("Paginate table when available", async () => {
      const next = page.getByRole("button", { name: "Next" });
      if ((await next.count()) > 0 && (await next.isEnabled())) {
        const pageLabel = page.locator(".pager-page");
        const before = await pageLabel.textContent();
        await next.click();
        await expect(pageLabel).not.toHaveText(before ?? "");
        await page.getByRole("button", { name: "Prev" }).click();
      }
    });
  });
});