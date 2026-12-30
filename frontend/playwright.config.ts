import { defineConfig } from '@playwright/test'

/** Runs against the app in Docker. Start that first; see the README. */
export default defineConfig({
  testDir: './e2e',
  testMatch: '*.e2e.ts',
  timeout: 30_000,
  forbidOnly: !!process.env.CI,
  reporter: 'list',
  use: {
    baseURL: process.env.BASE_URL ?? 'http://localhost:3000',
    // Uses the installed Chrome, so there is no separate browser to download.
    channel: 'chrome',
    trace: 'retain-on-failure',
  },
})
