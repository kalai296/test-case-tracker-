import { defineConfig, devices } from "@playwright/test";
import dotenv from "dotenv";
import path from "path";

dotenv.config({ path: path.resolve(__dirname, ".env") });

const API_BASE_URL = process.env.API_BASE_URL ?? "http://localhost:8090";
const CPX_API_BASE_URL = process.env.CPX_API_BASE_URL ?? "http://localhost:8082";
const UI_BASE_URL = process.env.UI_BASE_URL ?? "http://localhost:5173";

/** UI tests: headed locally; headless in CI or when PLAYWRIGHT_HEADLESS=1 */
const UI_HEADLESS = !!(process.env.CI || process.env.PLAYWRIGHT_HEADLESS === "1");

export default defineConfig({
  testDir: "./tests",
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  workers: process.env.CI ? 2 : undefined,
  reporter: [["list"], ["html", { open: "never" }]],
  outputDir: "test-results",
  use: {
    trace: "on-first-retry",
  },
  /* UI tests need :5173; script also checks API and can run docker compose */
  webServer: process.env.PLAYWRIGHT_SKIP_WEBSERVER
    ? undefined
    : {
        command: "bash ./start-ui.sh",
        url: UI_BASE_URL,
        reuseExistingServer: !process.env.CI,
        timeout: 180_000,
      },
  projects: [
    {
      name: "api",
      testMatch: /api\/.*\.spec\.ts/,
      testIgnore: /api\/cpx\/.*/,
      use: {
        baseURL: API_BASE_URL,
      },
    },
    {
      name: "cpx-api",
      testMatch: /api\/cpx\/.*\.spec\.ts/,
      fullyParallel: false,
      workers: 1,
      use: {
        baseURL: CPX_API_BASE_URL,
      },
    },
    {
      name: "ui",
      testMatch: /ui\/.*\.spec\.ts/,
      use: {
        ...devices["Desktop Chrome"],
        baseURL: UI_BASE_URL,
        headless: UI_HEADLESS,
      },
    },
  ],
});