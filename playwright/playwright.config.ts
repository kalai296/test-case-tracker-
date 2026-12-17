import { defineConfig, devices } from "@playwright/test";
import dotenv from "dotenv";
import path from "path";

dotenv.config({ path: path.resolve(__dirname, ".env") });

const API_BASE_URL = process.env.API_BASE_URL ?? "http://localhost:8090";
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
  projects: [
    {
      name: "api",
      testMatch: /api\/.*\.spec\.ts/,
      use: {
        baseURL: API_BASE_URL,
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