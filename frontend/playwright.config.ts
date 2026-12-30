import { defineConfig } from '@playwright/test';

const baseURL = 'http://127.0.0.1:3310';
export default defineConfig({
  testDir: './e2e',
  workers: 1,
  timeout: 45000,
  use: {
    baseURL,
    launchOptions: { executablePath: process.env.PLAYWRIGHT_EXECUTABLE_PATH },
  },
  webServer: {
    command:
      'npm run build && npm run start -- --hostname 127.0.0.1 --port 3310',
    url: baseURL + '/login',
    timeout: 180000,
    reuseExistingServer: false,
    stdout: 'pipe',
  },
});
