import { chromium } from 'playwright-core';
import { mkdir } from 'node:fs/promises';

const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH, headless: true });
const context = await browser.newContext({ viewport: { width: 1280, height: 800 } });
const page = await context.newPage();
try {
  await page.goto('http://localhost:5173/');
  await page.locator('#username').fill('e2e.ai.student');
  await page.locator('#password').fill(process.env.FIXTURE_PASSWORD);
  await page.getByRole('button', { name: 'Prijava', exact: true }).click();
  await page.getByRole('button', { name: 'Preporuke', exact: true }).click();
  await page.getByRole('button', { name: 'Prikaži preporuke' }).click();
  await Promise.race([
    page.locator('.recommendation-card').first().waitFor({ timeout: 60000 }),
    page.locator('main .error').first().waitFor({ timeout: 60000 })
  ]);
  if (await page.locator('main .error').count()) {
    console.log(JSON.stringify({ error: await page.locator('main .error').first().innerText() }));
    process.exitCode = 1;
  } else {
  const count = await page.locator('.recommendation-card').count();
  const text = await page.locator('.recommendation-card').first().innerText();
  if (!text.includes('Procijenjena usklađenost')) throw new Error('Nedostaje usklađenost');
  await mkdir('../tmp/ai-recommendation-verification', { recursive: true });
  await page.screenshot({ path: '../tmp/ai-recommendation-verification/desktop.png', fullPage: true });
  await page.setViewportSize({ width: 390, height: 844 });
  await page.screenshot({ path: '../tmp/ai-recommendation-verification/narrow.png', fullPage: true });
  await page.getByRole('button', { name: 'Pogledaj oglas' }).first().click();
  await page.getByRole('button', { name: 'Nazad na oglase' }).waitFor();
  console.log(JSON.stringify({ cards: count, detailOpened: true }));
  }
} finally {
  await browser.close();
}
