import { mkdir } from 'node:fs/promises';
import { resolve } from 'node:path';
import { chromium } from 'playwright-core';

const required = [
  'PLAYWRIGHT_CHROMIUM_PATH',
  'CV_SMOKE_STUDENT_USERNAME',
  'CV_SMOKE_STUDENT_PASSWORD',
  'CV_SMOKE_OTHER_USERNAME',
  'CV_SMOKE_OTHER_PASSWORD',
  'CV_SMOKE_MARKER',
  'CV_SMOKE_COMPANY_ID',
  'CV_SMOKE_TECHNOLOGY_ID'
];

for (const name of required) {
  if (!process.env[name]) throw new Error(`${name} je obavezan za CV browser smoke test.`);
}

const baseUrl = process.env.CV_SMOKE_BASE_URL || 'http://localhost:5173';
const marker = process.env.CV_SMOKE_MARKER;
const artifacts = resolve('test-artifacts');
const screenshots = {
  desktop: resolve(artifacts, `${marker}-cv-desktop.png`),
  narrow: resolve(artifacts, `${marker}-cv-narrow.png`)
};
const consoleErrors = [];
const pageErrors = [];
const failedResponses = [];

await mkdir(artifacts, { recursive: true });

function addDiagnostics(page) {
  page.on('console', (message) => {
    if (message.type() === 'error'
        && message.text() !== 'Failed to load resource: the server responded with a status of 401 ()'
        && message.text() !== 'Failed to load resource: the server responded with a status of 404 (Not Found)'
        && message.text() !== 'Failed to load resource: the server responded with a status of 409 ()') {
      consoleErrors.push(message.text());
    }
  });
  page.on('pageerror', (error) => pageErrors.push(error.message));
  page.on('response', (response) => {
    if (response.status() >= 400) failedResponses.push({ url: response.url(), status: response.status() });
  });
}

async function login(page, username, password) {
  await page.goto(baseUrl, { waitUntil: 'networkidle' });
  await page.locator('#username').fill(username);
  await page.locator('#password').fill(password);
  await page.getByRole('button', { name: 'Prijava' }).click();
  await page.getByRole('button', { name: 'Moj CV' }).waitFor();
}

function section(page, title) {
  return page.locator('.cv-section').filter({ has: page.getByRole('heading', { name: title, exact: true }) });
}

async function fillQualification(target, type = 'EDUCATION') {
  await target.getByLabel('Tip').selectOption(type);
  await target.getByLabel('Ustanova').fill(`${marker} ETF`);
  await target.getByLabel('Naziv programa ili obuke').fill('Računarstvo');
  await target.getByLabel('Početak').fill('2024-10-01');
  await target.getByLabel('Opis').fill('Prvi red opisa.\nDrugi red opisa.');
}

async function fillExperience(target) {
  await target.getByLabel('Tip').selectOption('INTERNSHIP');
  await target.getByLabel('Organizacija').fill(`${marker} Studio`);
  await target.getByLabel('Pozicija').fill('Praktikant');
  await target.getByLabel('Početak').fill('2025-03-01');
  await target.getByLabel('Opis').fill('Privremeni opis iskustva.');
}

const browser = await chromium.launch({ executablePath: process.env.PLAYWRIGHT_CHROMIUM_PATH, headless: true });

try {
  const context = await browser.newContext({ viewport: { width: 1280, height: 1000 } });
  const page = await context.newPage();
  addDiagnostics(page);
  page.on('dialog', (dialog) => dialog.accept());
  await login(page, process.env.CV_SMOKE_STUDENT_USERNAME, process.env.CV_SMOKE_STUDENT_PASSWORD);

  await page.locator('#query').fill(marker);
  await page.locator('#company').selectOption(process.env.CV_SMOKE_COMPANY_ID);
  await page.locator('#technology').selectOption(process.env.CV_SMOKE_TECHNOLOGY_ID);
  await page.getByRole('button', { name: 'Primijeni' }).click();
  await page.getByText('Ukupno dostupnih oglasa: 21').waitFor();
  await page.getByRole('button', { name: 'Sljedeća' }).click();
  await page.getByText('Stranica 2').waitFor();

  await page.getByRole('button', { name: 'Moj CV' }).click();
  await page.getByRole('heading', { name: 'Moj CV' }).waitFor();
  await page.getByText('Nema unesenih kvalifikacija.').waitFor();
  await page.getByText('Nema unesenog iskustva.').waitFor();

  await page.getByRole('button', { name: 'Uredi podatke' }).click();
  await page.getByRole('textbox', { name: 'Ime', exact: true }).fill(`${marker} Ana`);
  await page.getByRole('textbox', { name: 'Prezime', exact: true }).fill('Student');
  await page.getByLabel('Email').fill(`${marker.toLowerCase()}@example.test`);
  await page.getByLabel('Broj telefona').fill('+387 65 111 222');
  await page.getByRole('button', { name: 'Sačuvaj podatke' }).click();
  await page.getByText('Podaci su sačuvani.').waitFor();

  const qualifications = section(page, 'Obrazovanje i usavršavanje');
  await qualifications.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await fillQualification(qualifications);
  await qualifications.getByRole('button', { name: 'Sačuvaj' }).click();
  await qualifications.locator('.item-type', { hasText: 'Obrazovanje' }).waitFor();
  await qualifications.getByRole('button', { name: 'Uredi' }).click();
  await qualifications.getByLabel('Tip').selectOption('TRAINING');
  await qualifications.getByLabel('Završetak').fill('2024-12-31');
  await qualifications.getByRole('button', { name: 'Sačuvaj' }).click();
  await qualifications.locator('.item-type', { hasText: 'Usavršavanje' }).waitFor();

  await qualifications.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await fillQualification(qualifications);
  await qualifications.getByLabel('Početak').fill('2025-02-01');
  await qualifications.getByLabel('Završetak').fill('2025-01-31');
  await qualifications.getByRole('button', { name: 'Sačuvaj' }).click();
  await qualifications.getByText('Završetak ne može biti prije početka.').waitFor();
  await qualifications.getByRole('button', { name: 'Odustani' }).click();

  const experiences = section(page, 'Radno iskustvo i prethodne prakse');
  await experiences.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await fillExperience(experiences);
  await experiences.getByRole('button', { name: 'Sačuvaj' }).click();
  await experiences.getByText('Prethodna praksa').waitFor();
  await experiences.getByText('U toku').waitFor();
  await experiences.getByRole('button', { name: 'Uredi' }).click();
  await experiences.getByLabel('Pozicija').fill('Junior praktikant');
  await experiences.getByRole('button', { name: 'Sačuvaj' }).click();

  const skills = section(page, 'Vještine');
  await skills.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await skills.getByLabel('Naziv vještine').fill(`${marker} neposlato`);
  await skills.getByRole('button', { name: 'Odustani' }).click();
  if (await skills.getByText(`${marker} neposlato`).count()) throw new Error('Odustajanje je prikazalo neposlatu vještinu.');
  await skills.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await skills.getByLabel('Naziv vještine').fill(`${marker} Java`);
  await skills.getByLabel('Nivo znanja').fill('Napredno');
  await skills.getByRole('button', { name: 'Sačuvaj' }).click();
  await skills.getByText(`${marker} Java`).waitFor();
  await skills.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await skills.getByLabel('Naziv vještine').fill(`${marker} Java`);
  await skills.getByRole('button', { name: 'Sačuvaj' }).click();
  await skills.getByText('Vještina već postoji u CV-u.').waitFor();
  if (await skills.getByLabel('Naziv vještine').inputValue() !== `${marker} Java`) throw new Error('Unos vještine je izgubljen nakon konflikta.');
  await skills.getByRole('button', { name: 'Odustani' }).click();
  await skills.getByRole('button', { name: 'Uredi' }).click();
  await skills.getByLabel('Nivo znanja').fill('Stručno');
  await skills.getByRole('button', { name: 'Sačuvaj' }).click();

  const interests = section(page, 'Interesovanja');
  await interests.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await interests.getByRole('button', { name: 'Sačuvaj' }).click();
  await interests.getByText('Naziv interesovanja je obavezan.').waitFor();
  await interests.getByRole('button', { name: 'Odustani' }).click();
  await interests.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await interests.getByLabel('Naziv interesovanja').fill(`${marker} Robotika`);
  await interests.getByRole('button', { name: 'Sačuvaj' }).click();
  await interests.getByText(`${marker} Robotika`).waitFor();
  await interests.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await interests.getByLabel('Naziv interesovanja').fill(`${marker} Robotika`);
  await interests.getByRole('button', { name: 'Sačuvaj' }).click();
  await interests.getByText('Interesovanje već postoji u CV-u.').waitFor();
  if (await interests.getByLabel('Naziv interesovanja').inputValue() !== `${marker} Robotika`) throw new Error('Unos interesovanja je izgubljen nakon konflikta.');
  await interests.getByRole('button', { name: 'Odustani' }).click();

  await page.screenshot({ path: screenshots.desktop, fullPage: true });
  await page.setViewportSize({ width: 390, height: 844 });
  await page.screenshot({ path: screenshots.narrow, fullPage: true });

  await qualifications.getByRole('button', { name: 'Obriši' }).click();
  await experiences.getByRole('button', { name: 'Obriši' }).click();
  await skills.getByRole('button', { name: 'Obriši' }).click();
  await interests.getByRole('button', { name: 'Obriši' }).click();
  await page.getByRole('button', { name: 'Oglasi' }).click();
  await page.getByText('Stranica 2').waitFor();
  if (await page.locator('#query').inputValue() !== marker
      || await page.locator('#company').inputValue() !== process.env.CV_SMOKE_COMPANY_ID
      || await page.locator('#technology').inputValue() !== process.env.CV_SMOKE_TECHNOLOGY_ID) {
    throw new Error('Povratak na oglase nije sačuvao filtere i stranicu.');
  }

  await page.getByRole('button', { name: 'Odjava' }).click();
  await page.getByRole('heading', { name: 'Studentske prakse Student' }).waitFor();
  await login(page, process.env.CV_SMOKE_OTHER_USERNAME, process.env.CV_SMOKE_OTHER_PASSWORD);
  await page.getByRole('button', { name: 'Moj CV' }).click();
  await page.getByText('Nema unesenih kvalifikacija.').waitFor();
  if (await page.getByText(marker).count()) throw new Error('CV prethodnog studenta ostao je vidljiv nakon nove prijave.');

  const unexpectedResponses = failedResponses.filter(({ url, status }) => {
    const path = new URL(url).pathname;
    return !(status === 401 && path === '/api/auth/me')
      && !(status === 404 && path === '/favicon.ico')
      && !(status === 409 && (path === '/api/student/cv/skills' || path === '/api/student/cv/interests'));
  });
  if (consoleErrors.length || pageErrors.length || unexpectedResponses.length) {
    throw new Error(`Browser greške: ${JSON.stringify({ consoleErrors, pageErrors, unexpectedResponses })}`);
  }
  process.stdout.write(`${JSON.stringify({ screenshots, consoleErrors: consoleErrors.length, pageErrors: pageErrors.length, expectedResponses: failedResponses.length })}\n`);
  await context.close();
} finally {
  await browser.close();
}
