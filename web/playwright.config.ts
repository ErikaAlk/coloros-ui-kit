import { defineConfig } from '@playwright/test';
import { targetsFile } from './acceptance/targets';

const port = 6007;

/** 四类视口：手机、平板（竖屏与横屏）、PC、宽屏。 */
export const viewports = {
  phone: { viewport: { width: 390, height: 844 }, hasTouch: true, isMobile: true, deviceScaleFactor: 2 },
  'tablet-portrait': { viewport: { width: 820, height: 1180 }, hasTouch: true, isMobile: true, deviceScaleFactor: 1 },
  'tablet-landscape': { viewport: { width: 1180, height: 820 }, hasTouch: true, isMobile: true, deviceScaleFactor: 1 },
  pc: { viewport: { width: 1440, height: 900 }, deviceScaleFactor: 1 },
  wide: { viewport: { width: 1920, height: 1080 }, deviceScaleFactor: 1 },
} as const;

export default defineConfig({
  testDir: 'acceptance',
  outputDir: 'dist/acceptance/results',
  reporter: [['list'], ['json', { outputFile: 'dist/acceptance/report.json' }]],
  workers: 1,
  fullyParallel: false,
  timeout: 30_000,
  expect: { timeout: 5_000 },
  use: {
    baseURL: `http://127.0.0.1:${port}`,
    locale: 'zh-CN',
    browserName: 'chromium',
    launchOptions: process.env.CO_CHROMIUM ? { executablePath: process.env.CO_CHROMIUM } : {},
  },
  projects: Object.entries(viewports).map(([name, use]) => ({ name, use })),
  webServer: targetsFile ? undefined : { command: `npx vite preview --outDir dist/storybook --port ${port} --strictPort --host 127.0.0.1`, port, reuseExistingServer: true },
});
