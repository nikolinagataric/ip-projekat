import { mkdir } from 'node:fs/promises';
import { resolve } from 'node:path';
import { chromium } from 'playwright-core';

const required = [
  'PLAYWRIGHT_CHROMIUM_PATH',
  'SMOKE_STUDENT_USERNAME',
  'SMOKE_STUDENT_PASSWORD',
  'SMOKE_MARKER',
  'SMOKE_COMPANY_ID',
  'SMOKE_TECHNOLOGY_ID'
];

for (const name of required) {
  if (!process.env[name]) {
    throw new Error(`${name} je obavezan za browser smoke test.`);
  }
}

const baseUrl = process.env.SMOKE_BASE_URL || 'http://localhost:5173';
const marker = process.env.SMOKE_MARKER;
const artifactDirectory = resolve('test-artifacts');
const screenshotPath = resolve(artifactDirectory, `${marker}-narrow.png`);
const consoleErrors = [];
const pageErrors = [];
const failedResponses = [];

await mkdir(artifactDirectory, { recursive: true });

const browser = await chromium.launch({
  executablePath: process.env.PLAYWRIGHT_CHROMIUM_PATH,
  headless: true
});

try {
  const context = await browser.newContext({ viewport: { width: 390, height: 844 } });
  const page = await context.newPage();
  page.on('console', message => {
    if (message.type() === 'error' && message.text() !== 'Failed to load resource: the server responded with a status of 401 ()'
        && message.text() !== 'Failed to load resource: the server responded with a status of 404 (Not Found)') {
      consoleErrors.push(message.text());
    }
  });
  page.on('pageerror', error => pageErrors.push(error.message));
  page.on('response', response => {
    if (response.status() >= 400) {
      failedResponses.push({ url: response.url(), status: response.status() });
    }
  });

  await page.goto(baseUrl, { waitUntil: 'networkidle' });
  await page.locator('#username').fill(process.env.SMOKE_STUDENT_USERNAME);
  await page.locator('#password').fill(process.env.SMOKE_STUDENT_PASSWORD);
  await page.getByRole('button', { name: 'Prijava' }).click();
  await page.getByRole('heading', { name: 'Dostupni oglasi za praksu' }).waitFor();

  await page.locator('#query').fill(marker);
  await page.locator('#company').selectOption(process.env.SMOKE_COMPANY_ID);
  await page.locator('#technology').selectOption(process.env.SMOKE_TECHNOLOGY_ID);
  await page.getByRole('button', { name: 'Primijeni' }).click();
  await page.getByText('Ukupno dostupnih oglasa: 21').waitFor();

  await page.locator('#query').fill(`${marker} MISSING`);
  await page.getByRole('button', { name: 'Primijeni' }).click();
  await page.getByText('Nema dostupnih oglasa za izabranu kombinaciju filtera.').waitFor();

  await page.locator('#query').fill(marker);
  await page.getByRole('button', { name: 'Primijeni' }).click();
  await page.getByText('Ukupno dostupnih oglasa: 21').waitFor();
  await page.getByRole('button', { name: 'Sljedeća' }).click();
  await page.getByText('Stranica 2').waitFor();

  await page.locator('button.title-link').first().click();
  await page.getByRole('heading', { name: new RegExp(marker) }).waitFor();
  await page.getByRole('button', { name: 'Nazad na oglase' }).click();
  await page.getByText('Stranica 2').waitFor();

  if (await page.locator('#query').inputValue() !== marker
      || await page.locator('#company').inputValue() !== process.env.SMOKE_COMPANY_ID
      || await page.locator('#technology').inputValue() !== process.env.SMOKE_TECHNOLOGY_ID) {
    throw new Error('Povratak sa detalja nije sačuvao primijenjene filtere i stranicu.');
  }

  await page.screenshot({ path: screenshotPath, fullPage: true });
  await page.getByRole('button', { name: 'Odjava' }).click();
  await page.getByRole('heading', { name: 'Studentske prakse Student' }).waitFor();

  const unexpectedResponses = failedResponses.filter(({ url, status }) => {
    const path = new URL(url).pathname;
    return !(status === 401 && path === '/api/auth/me') && !(status === 404 && path === '/favicon.ico');
  });
  if (consoleErrors.length > 0 || pageErrors.length > 0 || unexpectedResponses.length > 0) {
    throw new Error(`Browser greške: ${JSON.stringify({ consoleErrors, pageErrors, unexpectedResponses })}`);
  }

  process.stdout.write(`${JSON.stringify({
    viewport: '390x844',
    screenshotPath,
    consoleErrors: consoleErrors.length,
    pageErrors: pageErrors.length,
    expectedResponses: failedResponses.length
  })}\n`);
  await context.close();
} finally {
  await browser.close();
}
