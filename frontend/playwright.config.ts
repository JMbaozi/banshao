import { defineConfig, devices } from "@playwright/test";

const reuseExistingServer = !process.env.CI;
const externalBaseURL = process.env.E2E_BASE_URL;

export default defineConfig({
  testDir: "./tests/e2e",
  fullyParallel: false,
  workers: 1,
  timeout: 45_000,
  expect: { timeout: 8_000 },
  reporter: [["list"]],
  use: {
    baseURL: externalBaseURL ?? "http://127.0.0.1:5173",
    channel: "chrome",
    trace: "retain-on-failure",
    screenshot: "only-on-failure"
  },
  projects: [
    {
      name: "desktop-chrome",
      use: { ...devices["Desktop Chrome"], viewport: { width: 1280, height: 900 } }
    }
  ],
  webServer: externalBaseURL
    ? undefined
    : [
        {
          command: "..\\.venv\\Scripts\\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000",
          cwd: "../backend",
          url: "http://127.0.0.1:8000/api/v1/health",
          reuseExistingServer,
          timeout: 30_000
        },
        {
          command: "pnpm dev --host 127.0.0.1",
          url: "http://127.0.0.1:5173/login",
          reuseExistingServer,
          timeout: 30_000
        }
      ]
});
