import { mkdir } from 'node:fs/promises';
import { resolve } from 'node:path';
import { chromium } from 'playwright-core';

const required = [
  'PLAYWRIGHT_CHROMIUM_PATH',
  'CV_PDF_SMOKE_STUDENT_USERNAME',
  'CV_PDF_SMOKE_STUDENT_PASSWORD',
  'CV_PDF_SMOKE_EMPTY_USERNAME',
  'CV_PDF_SMOKE_EMPTY_PASSWORD',
  'CV_PDF_SMOKE_IMAGE'
];

for (const name of required) {
  if (!process.env[name]) throw new Error(`${name} je obavezan za PDF browser smoke test.`);
}

const baseUrl = process.env.CV_SMOKE_BASE_URL || 'http://localhost:5173';
const artifacts = resolve('test-artifacts/cv-pdf-smoke');
await mkdir(artifacts, { recursive: true });

async function login(page, username, password) {
  await page.goto(baseUrl, { waitUntil: 'networkidle' });
  await page.locator('#username').fill(username);
  await page.locator('#password').fill(password);
  await page.getByRole('button', { name: 'Prijava' }).click();
  await page.getByRole('button', { name: 'Moj CV' }).waitFor();
}

async function download(page, fileName) {
  const downloadEvent = page.waitForEvent('download');
  await page.getByRole('button', { name: 'Preuzmi PDF' }).click();
  const download = await downloadEvent;
  if (download.suggestedFilename() !== 'cv.pdf') throw new Error('Preuzimanje nema očekivani naziv cv.pdf.');
  await download.saveAs(resolve(artifacts, fileName));
}

const browser = await chromium.launch({ executablePath: process.env.PLAYWRIGHT_CHROMIUM_PATH, headless: true });

try {
  const context = await browser.newContext({ acceptDownloads: true, viewport: { width: 1280, height: 900 } });
  const page = await context.newPage();
  const errors = [];
  page.on('pageerror', (error) => errors.push(error.message));
  page.on('dialog', (dialog) => dialog.accept());

  await login(page, process.env.CV_PDF_SMOKE_STUDENT_USERNAME, process.env.CV_PDF_SMOKE_STUDENT_PASSWORD);
  await page.getByRole('button', { name: 'Moj CV' }).click();
  await page.getByRole('heading', { name: 'Moj CV' }).waitFor();
  await page.getByRole('button', { name: 'Uredi podatke' }).click();
  await page.getByRole('textbox', { name: 'Ime', exact: true }).fill('Saved PDF');
  await page.getByRole('button', { name: 'Sačuvaj podatke' }).click();
  await page.getByText('Podaci su sačuvani.').waitFor();
  await page.getByLabel('Izaberite fotografiju').setInputFiles(process.env.CV_PDF_SMOKE_IMAGE);
  await page.getByRole('button', { name: 'Sačuvaj fotografiju' }).click();
  await page.getByRole('img', { name: 'Fotografija studenta' }).waitFor();
  await page.getByRole('button', { name: 'Uredi podatke' }).click();
  await page.getByRole('textbox', { name: 'Ime', exact: true }).fill('Unsaved PDF input');
  await download(page, 'saved-cv-with-photo.pdf');
  if (await page.getByRole('textbox', { name: 'Ime', exact: true }).inputValue() !== 'Unsaved PDF input') {
    throw new Error('Preuzimanje je izgubilo neposlati unos profila.');
  }
  await page.screenshot({ path: resolve(artifacts, 'desktop.png'), fullPage: true });
  await page.setViewportSize({ width: 390, height: 844 });
  await page.screenshot({ path: resolve(artifacts, 'narrow.png'), fullPage: true });
  await page.getByRole('button', { name: 'Odjava' }).click();

  await login(page, process.env.CV_PDF_SMOKE_EMPTY_USERNAME, process.env.CV_PDF_SMOKE_EMPTY_PASSWORD);
  await page.getByRole('button', { name: 'Moj CV' }).click();
  await page.getByText('Nema unesenih kvalifikacija.').waitFor();
  await download(page, 'empty-cv.pdf');

  if (errors.length) throw new Error(`Runtime greške: ${JSON.stringify(errors)}`);
  await context.close();
  process.stdout.write('CV PDF browser smoke test je prošao.\n');
} finally {
  await browser.close();
}
