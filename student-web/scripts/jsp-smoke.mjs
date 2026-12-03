import { mkdir } from 'node:fs/promises';
import { resolve } from 'node:path';
import { chromium } from 'playwright-core';

const required = [
  'PLAYWRIGHT_CHROMIUM_PATH',
  'SMOKE_FACULTY_USERNAME',
  'SMOKE_FACULTY_PASSWORD',
  'SMOKE_MARKER'
];

for (const name of required) {
  if (!process.env[name]) {
    throw new Error(`${name} je obavezan za JSP browser smoke test.`);
  }
}

const facultyBase = process.env.SMOKE_FACULTY_URL || 'http://localhost:8081/faculty-web';
const companyBase = process.env.SMOKE_COMPANY_URL || 'http://localhost:8081/company-web';
const marker = process.env.SMOKE_MARKER;
const companyName = marker;
const companyUsername = `e2e.jsp.${marker.replace(/[^0-9]/g, '')}`;
const companyPassword = `JspSmoke!${marker.slice(-10)}`;
const mainTitle = `${marker} OBJAVLJEN`;
const deletedTitle = `${marker} OBRISAN`;
const invalidTitle = `${marker} NEISPRAVAN`;
const artifacts = resolve('test-artifacts');
const screenshots = {
  facultyDesktop: resolve(artifacts, `${marker}-faculty-desktop.png`),
  facultyNarrow: resolve(artifacts, `${marker}-faculty-narrow.png`),
  companyNarrow: resolve(artifacts, `${marker}-company-narrow.png`)
};
const consoleErrors = [];
const pageErrors = [];
const failedResponses = [];

await mkdir(artifacts, { recursive: true });

function attachDiagnostics(page) {
  page.on('console', message => {
    if (message.type() === 'error' && message.text() !== 'Failed to load resource: the server responded with a status of 404 (Not Found)') {
      consoleErrors.push(message.text());
    }
  });
  page.on('pageerror', error => pageErrors.push(error.message));
  page.on('response', response => {
    if (response.status() >= 400) {
      failedResponses.push({ url: response.url(), status: response.status() });
    }
  });
}

async function login(page, baseUrl, username, password, expectedText) {
  await page.goto(`${baseUrl}/login`, { waitUntil: 'domcontentloaded' });
  await page.locator('input[name="username"]').fill(username);
  await page.locator('input[name="password"]').fill(password);
  await page.getByRole('button', { name: 'Prijava' }).click();
  await page.getByText(expectedText, { exact: true }).first().waitFor();
}

async function fillDraft(page, title, { invalidPeriod = false } = {}) {
  await page.locator('input[name="title"]').fill(title);
  await page.locator('textarea[name="description"]').fill('Privremeni JSP browser fixture oglas.');
  await page.locator('textarea[name="requirements"]').fill('Privremeni zahtjev.');
  await page.locator('input[name="periodStartDate"]').fill('2026-12-10');
  await page.locator('input[name="periodEndDate"]').fill(invalidPeriod ? '2026-12-09' : '2026-12-20');
  await page.locator('input[name="applicationDeadline"]').fill('2026-12-05');
  await page.locator('input[name="technologyIds"]').first().check();
}

const browser = await chromium.launch({
  executablePath: process.env.PLAYWRIGHT_CHROMIUM_PATH,
  headless: true
});

try {
  const facultyContext = await browser.newContext({ viewport: { width: 1280, height: 900 } });
  const facultyPage = await facultyContext.newPage();
  attachDiagnostics(facultyPage);
  facultyPage.on('dialog', dialog => dialog.accept());
  await login(
    facultyPage,
    facultyBase,
    process.env.SMOKE_FACULTY_USERNAME,
    process.env.SMOKE_FACULTY_PASSWORD,
    'Kompanije'
  );

  await facultyPage.getByRole('link', { name: 'Nova kompanija' }).click();
  await facultyPage.locator('input[name="companyName"]').fill(`${marker} NEISPRAVNA`);
  await facultyPage.locator('input[name="username"]').fill(`${companyUsername}.invalid`);
  await facultyPage.locator('input[name="password"]').fill('kratko1');
  await facultyPage.getByRole('button', { name: 'Kreiraj kompaniju' }).click();
  const invalidCompanyMessage = await facultyPage.locator('input[name="password"]').evaluate(input => input.validationMessage);
  if (!invalidCompanyMessage) {
    throw new Error('Neispravna forma kompanije nije prikazala browser validacionu poruku.');
  }

  await facultyPage.locator('input[name="companyName"]').fill(companyName);
  await facultyPage.locator('input[name="username"]').fill(companyUsername);
  await facultyPage.locator('input[name="password"]').fill(companyPassword);
  await facultyPage.getByRole('checkbox').check();
  await facultyPage.getByRole('button', { name: 'Kreiraj kompaniju' }).click();
  await facultyPage.getByText('Kompanija je kreirana.').waitFor();
  await facultyPage.getByRole('textbox', { name: 'Pretraga' }).fill(marker);
  await facultyPage.getByRole('button', { name: 'Pretraži' }).click();
  await facultyPage.getByText(companyName, { exact: true }).waitFor();
  await facultyPage.screenshot({ path: screenshots.facultyDesktop, fullPage: true });

  const companyContext = await browser.newContext({ viewport: { width: 1280, height: 900 } });
  const companyPage = await companyContext.newPage();
  attachDiagnostics(companyPage);
  companyPage.on('dialog', dialog => dialog.accept());
  await login(companyPage, companyBase, companyUsername, companyPassword, 'Moji oglasi');

  await companyPage.getByRole('link', { name: 'Nova praksa' }).click();
  await fillDraft(companyPage, invalidTitle, { invalidPeriod: true });
  await companyPage.getByRole('button', { name: 'Kreiraj nacrt' }).click();
  const invalidPeriodMessage = await companyPage.locator('input[name="periodEndDate"]').evaluate(input => input.validationMessage);
  if (!invalidPeriodMessage) {
    throw new Error('Neispravan period nije prikazao browser validacionu poruku.');
  }

  await companyPage.locator('input[name="periodEndDate"]').fill('2026-12-20');
  await companyPage.getByRole('button', { name: 'Kreiraj nacrt' }).click();
  await companyPage.getByText('Nacrt oglasa je kreiran.').waitFor();
  await companyPage.getByRole('link', { name: 'Uredi nacrt' }).click();
  await companyPage.locator('input[name="title"]').fill(mainTitle);
  await companyPage.locator('textarea[name="description"]').fill('Izmijenjen privremeni JSP browser fixture oglas.');
  await companyPage.getByRole('button', { name: 'Sačuvaj nacrt' }).click();
  await companyPage.getByText('Nacrt oglasa je izmijenjen.').waitFor();

  await companyPage.getByRole('link', { name: 'Nova praksa' }).click();
  await fillDraft(companyPage, deletedTitle);
  await companyPage.getByRole('button', { name: 'Kreiraj nacrt' }).click();
  await companyPage.getByText('Nacrt oglasa je kreiran.').waitFor();
  const deletedRow = companyPage.locator('tr').filter({ hasText: deletedTitle });
  await deletedRow.getByRole('button', { name: 'Obriši nacrt' }).click();
  await companyPage.getByText('Nacrt oglasa je obrisan.').waitFor();

  const mainRow = companyPage.locator('tr').filter({ hasText: mainTitle });
  await mainRow.getByRole('button', { name: 'Objavi' }).click();
  await companyPage.getByText('Oglas je objavljen.').waitFor();

  await facultyPage.getByRole('link', { name: 'Oglasi' }).click();
  await facultyPage.getByRole('textbox', { name: 'Pretraga' }).fill(marker);
  await facultyPage.getByRole('button', { name: 'Primijeni filtere' }).click();
  await facultyPage.getByRole('link', { name: mainTitle }).click();
  await facultyPage.getByRole('heading', { name: mainTitle }).waitFor();
  await facultyPage.getByRole('link', { name: 'Nazad na oglase' }).click();

  await companyPage.goto(`${companyBase}/internships`, { waitUntil: 'domcontentloaded' });
  await companyPage.setViewportSize({ width: 390, height: 844 });
  await companyPage.screenshot({ path: screenshots.companyNarrow, fullPage: true });
  await mainRow.getByRole('button', { name: 'Zatvori' }).click();
  await companyPage.getByText('Oglas je zatvoren.').waitFor();

  await facultyPage.getByRole('link', { name: 'Kompanije' }).click();
  await facultyPage.getByRole('textbox', { name: 'Pretraga' }).fill(marker);
  await facultyPage.getByRole('button', { name: 'Pretraži' }).click();
  const companyRow = facultyPage.locator('tr').filter({ hasText: companyName });
  await companyRow.getByRole('button', { name: 'Deaktiviraj' }).click();
  await facultyPage.getByText('Aktivnost kompanije je izmijenjena.').waitFor();
  await companyPage.goto(`${companyBase}/internships`, { waitUntil: 'domcontentloaded' });
  await companyPage.locator('input[name="username"]').waitFor();

  await companyRow.getByRole('button', { name: 'Aktiviraj' }).click();
  await facultyPage.getByText('Aktivnost kompanije je izmijenjena.').waitFor();
  await companyPage.goto(`${companyBase}/internships`, { waitUntil: 'domcontentloaded' });
  await companyPage.locator('input[name="username"]').waitFor();

  await facultyPage.setViewportSize({ width: 390, height: 844 });
  await facultyPage.screenshot({ path: screenshots.facultyNarrow, fullPage: true });
  await facultyPage.getByRole('button', { name: 'Odjava' }).click();
  await facultyPage.locator('input[name="username"]').waitFor();

  const unexpectedResponses = failedResponses.filter(({ url, status }) => {
    const path = new URL(url).pathname;
    return !(status === 404 && path === '/favicon.ico');
  });
  if (consoleErrors.length > 0 || pageErrors.length > 0 || unexpectedResponses.length > 0) {
    throw new Error(`Browser greške: ${JSON.stringify({ consoleErrors, pageErrors, unexpectedResponses })}`);
  }

  process.stdout.write(`${JSON.stringify({
    marker,
    companyUsername,
    screenshots,
    consoleErrors: consoleErrors.length,
    pageErrors: pageErrors.length,
    expectedResponses: failedResponses.length
  })}\n`);
  await facultyContext.close();
  await companyContext.close();
} finally {
  await browser.close();
}
