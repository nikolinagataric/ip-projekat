import { chromium } from 'playwright-core';

const required = [
  'PLAYWRIGHT_CHROMIUM_PATH',
  'CV_SMOKE_STUDENT_USERNAME',
  'CV_SMOKE_STUDENT_PASSWORD',
  'CV_SMOKE_OTHER_USERNAME',
  'CV_SMOKE_OTHER_PASSWORD',
  'CV_SMOKE_MARKER'
];

for (const name of required) {
  if (!process.env[name]) throw new Error(`${name} je obavezan za CV regresioni test.`);
}

const baseUrl = process.env.CV_SMOKE_BASE_URL || 'http://localhost:5173';
const marker = process.env.CV_SMOKE_MARKER;
const dialogs = [];
const browser = await chromium.launch({ executablePath: process.env.PLAYWRIGHT_CHROMIUM_PATH, headless: true });

function section(page, title) {
  return page.locator('.cv-section').filter({ has: page.getByRole('heading', { name: title, exact: true }) });
}

async function login(page, username, password) {
  await page.goto(baseUrl, { waitUntil: 'networkidle' });
  await page.locator('#username').fill(username);
  await page.locator('#password').fill(password);
  await page.getByRole('button', { name: 'Prijava' }).click();
  await page.getByRole('button', { name: 'Moj CV' }).waitFor();
}

async function waitFor(condition) {
  for (let attempt = 0; attempt < 40; attempt += 1) {
    if (condition()) return;
    await new Promise((resolve) => setTimeout(resolve, 50));
  }
  throw new Error('Kontrolisano kašnjenje nije pokrenuto.');
}

async function delayPost(page, path) {
  let releaseResponse;
  let started = false;
  const responseReleased = new Promise((resolve) => { releaseResponse = resolve; });
  await page.route(path, async (route) => {
    if (route.request().method() !== 'POST' || started) return route.continue();
    started = true;
    const response = await route.fetch();
    await responseReleased;
    await route.fulfill({ response });
  });
  return {
    waitUntilStarted: () => waitFor(() => started),
    release: releaseResponse,
    remove: () => page.unroute(path)
  };
}

try {
  const context = await browser.newContext();
  const page = await context.newPage();
  const errors = [];
  page.on('pageerror', (error) => errors.push(error.message));
  page.on('dialog', (dialog) => (dialogs.shift() === 'dismiss' ? dialog.dismiss() : dialog.accept()));

  await login(page, process.env.CV_SMOKE_STUDENT_USERNAME, process.env.CV_SMOKE_STUDENT_PASSWORD);
  await page.getByRole('button', { name: 'Moj CV' }).click();
  await page.getByRole('heading', { name: 'Moj CV' }).waitFor();
  const qualifications = section(page, 'Obrazovanje i usavršavanje');
  const experiences = section(page, 'Radno iskustvo i prethodne prakse');
  const skills = section(page, 'Vještine');
  const interests = section(page, 'Interesovanja');

  let pdfStarted = false;
  let releasePdf;
  const delayedPdf = new Promise((resolve) => { releasePdf = resolve; });
  let downloadRequests = 0;
  await page.route('**/api/student/cv/pdf', async (route) => {
    if (pdfStarted) return route.continue();
    pdfStarted = true;
    downloadRequests += 1;
    const response = await route.fetch();
    await delayedPdf;
    await route.fulfill({ response });
  });
  const delayedDownload = page.waitForEvent('download');
  await page.getByRole('button', { name: 'Preuzmi PDF' }).click();
  await waitFor(() => pdfStarted);
  if (!await page.getByRole('button', { name: 'Preuzimanje…' }).isDisabled()) throw new Error('PDF dugme nije blokirano tokom preuzimanja.');
  await page.getByRole('button', { name: 'Preuzimanje…' }).evaluate((button) => button.click());
  if (downloadRequests !== 1) throw new Error('Dupli klik je pokrenuo dodatno PDF preuzimanje.');
  releasePdf();
  await delayedDownload;
  await page.unroute('**/api/student/cv/pdf');

  await page.getByRole('button', { name: 'Uredi podatke' }).click();
  await page.getByRole('textbox', { name: 'Ime', exact: true }).fill(`nesnimljen ${marker}`);
  await page.route('**/api/student/cv/pdf', async (route) => {
    await route.fulfill({ status: 500, contentType: 'application/json', body: JSON.stringify({ error: 'Simulirana PDF greška.' }) });
  });
  await page.getByRole('button', { name: 'Preuzmi PDF' }).click();
  await page.getByText('Simulirana PDF greška.').waitFor();
  if (await page.getByRole('textbox', { name: 'Ime', exact: true }).inputValue() !== `nesnimljen ${marker}`) throw new Error('PDF greška je izgubila neposlati unos profila.');
  await page.unroute('**/api/student/cv/pdf');
  await page.getByRole('button', { name: 'Odustani' }).click();

  let releaseProfile;
  let profileStarted = false;
  const profileReleased = new Promise((resolve) => { releaseProfile = resolve; });
  await page.route('**/api/student/cv/profile', async (route) => {
    if (route.request().method() !== 'PUT' || profileStarted) return route.continue();
    profileStarted = true;
    const response = await route.fetch();
    await profileReleased;
    await route.fulfill({ response });
  });
  await page.getByRole('button', { name: 'Uredi podatke' }).click();
  await page.getByRole('textbox', { name: 'Ime', exact: true }).fill(`${marker} profil`);
  await page.getByRole('button', { name: 'Sačuvaj podatke' }).click();
  await waitFor(() => profileStarted);
  if (!await page.getByRole('textbox', { name: 'Ime', exact: true }).isDisabled()) throw new Error('Profil ostaje izmjenjiv tokom snimanja.');
  if (!await page.getByRole('button', { name: 'Preuzmi PDF' }).isDisabled()) throw new Error('PDF dugme ostaje dostupno tokom snimanja profila.');
  releaseProfile();
  await page.getByText('Podaci su sačuvani.').waitFor();
  await page.unroute('**/api/student/cv/profile');

  const qualificationDelay = await delayPost(page, '**/api/student/cv/qualifications');
  await qualifications.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await qualifications.getByLabel('Ustanova').fill(`${marker} ustanova`);
  await qualifications.getByLabel('Naziv programa ili obuke').fill(`${marker} program`);
  await qualifications.getByLabel('Početak').fill('2025-01-01');
  await qualifications.getByRole('button', { name: 'Sačuvaj' }).click();
  await qualificationDelay.waitUntilStarted();
  if (!await qualifications.getByLabel('Tip').isDisabled() || !await qualifications.getByLabel('Opis').isDisabled()) throw new Error('Kvalifikacija ostaje izmjenjiva tokom snimanja.');
  qualificationDelay.release();
  await qualifications.getByText(`${marker} program`).waitFor();
  await qualificationDelay.remove();

  const experienceDelay = await delayPost(page, '**/api/student/cv/experiences');
  await experiences.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await experiences.getByLabel('Organizacija').fill(`${marker} organizacija`);
  await experiences.getByLabel('Pozicija').fill(`${marker} pozicija`);
  await experiences.getByLabel('Početak').fill('2025-02-01');
  await experiences.getByRole('button', { name: 'Sačuvaj' }).click();
  await experienceDelay.waitUntilStarted();
  if (!await experiences.getByLabel('Organizacija').isDisabled() || !await experiences.getByLabel('Opis').isDisabled()) throw new Error('Iskustvo ostaje izmjenjivo tokom snimanja.');
  experienceDelay.release();
  await experiences.getByText(`${marker} pozicija`).waitFor();
  await experienceDelay.remove();

  const skillDelay = await delayPost(page, '**/api/student/cv/skills');
  await skills.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await skills.getByLabel('Naziv vještine').fill(`${marker} blokirana vještina`);
  await skills.getByRole('button', { name: 'Sačuvaj' }).click();
  await skillDelay.waitUntilStarted();
  if (!await skills.getByLabel('Naziv vještine').isDisabled() || !await skills.getByLabel('Nivo znanja').isDisabled()) throw new Error('Vještina ostaje izmjenjiva tokom snimanja.');
  skillDelay.release();
  await skills.getByText(`${marker} blokirana vještina`).waitFor();
  await skillDelay.remove();

  const interestDelay = await delayPost(page, '**/api/student/cv/interests');
  await interests.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await interests.getByLabel('Naziv interesovanja').fill(`${marker} blokirano interesovanje`);
  await interests.getByRole('button', { name: 'Sačuvaj' }).click();
  await interestDelay.waitUntilStarted();
  if (!await interests.getByLabel('Naziv interesovanja').isDisabled()) throw new Error('Interesovanje ostaje izmjenjivo tokom snimanja.');
  interestDelay.release();
  await interests.getByText(`${marker} blokirano interesovanje`).waitFor();
  await interestDelay.remove();

  await skills.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await skills.getByLabel('Naziv vještine').fill(`${marker} osvježi`);
  dialogs.push('dismiss');
  await page.getByRole('button', { name: 'Osvježi CV' }).click();
  if (await skills.getByLabel('Naziv vještine').inputValue() !== `${marker} osvježi`) throw new Error('Odbijeno osvježavanje je izgubilo unos.');
  dialogs.push('accept');
  await page.getByRole('button', { name: 'Osvježi CV' }).click();
  await skills.getByLabel('Naziv vještine').waitFor({ state: 'detached' });

  await skills.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await skills.getByLabel('Naziv vještine').fill(`${marker} zamjena`);
  dialogs.push('dismiss');
  await skills.getByRole('button', { name: 'Dodaj', exact: true }).click();
  if (await skills.getByLabel('Naziv vještine').inputValue() !== `${marker} zamjena`) throw new Error('Odbijena zamjena je izgubila unos.');
  dialogs.push('accept');
  await skills.getByRole('button', { name: 'Dodaj', exact: true }).click();
  if (await skills.getByLabel('Naziv vještine').inputValue() !== '') throw new Error('Potvrđena zamjena nije odbacila prethodni unos.');
  await skills.getByRole('button', { name: 'Odustani' }).click();

  await skills.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await skills.getByLabel('Naziv vještine').fill(`${marker} navigacija`);
  dialogs.push('dismiss');
  await page.getByRole('button', { name: 'Oglasi' }).click();
  if (await skills.getByLabel('Naziv vještine').inputValue() !== `${marker} navigacija`) throw new Error('Odbijena navigacija je izgubila unos.');
  dialogs.push('accept');
  await page.getByRole('button', { name: 'Oglasi' }).click();
  await page.getByRole('heading', { name: 'Dostupni oglasi za praksu' }).waitFor();
  await page.getByRole('button', { name: 'Moj CV' }).click();
  await page.getByRole('heading', { name: 'Moj CV' }).waitFor();

  await skills.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await skills.getByLabel('Naziv vještine').fill(`${marker} odjava`);
  dialogs.push('dismiss');
  await page.getByRole('button', { name: 'Odjava' }).click();
  await page.getByRole('heading', { name: 'Moj CV' }).waitFor();
  if (await skills.getByLabel('Naziv vještine').inputValue() !== `${marker} odjava`) throw new Error('Odbijena odjava je izgubila unos.');
  await skills.getByRole('button', { name: 'Odustani' }).click();

  await skills.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await skills.getByLabel('Naziv vještine').fill(`${marker} prihvaćena odjava`);
  dialogs.push('accept');
  await page.getByRole('button', { name: 'Odjava' }).click();
  await page.getByRole('heading', { name: 'Studentske prakse Student' }).waitFor();
  await login(page, process.env.CV_SMOKE_STUDENT_USERNAME, process.env.CV_SMOKE_STUDENT_PASSWORD);
  await page.getByRole('button', { name: 'Moj CV' }).click();
  await page.getByRole('heading', { name: 'Moj CV' }).waitFor();

  await page.route('**/api/auth/logout', async (route) => {
    await route.fulfill({ status: 500, contentType: 'application/json', body: JSON.stringify({ error: 'Privremena greška.' }) });
  });
  await page.getByRole('button', { name: 'Odjava' }).click();
  await page.getByText('Odjava nije potvrđena. Pokušajte ponovo.').waitFor();
  await page.getByRole('heading', { name: 'Moj CV' }).waitFor();
  await page.unroute('**/api/auth/logout');

  let delayed = false;
  let releaseSkill;
  const skillResponse = new Promise((resolve) => { releaseSkill = resolve; });
  await page.route('**/api/student/cv/skills', async (route) => {
    if (route.request().method() !== 'POST' || delayed) return route.continue();
    delayed = true;
    const response = await route.fetch();
    await skillResponse;
    await route.fulfill({ response });
  });
  await skills.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await skills.getByLabel('Naziv vještine').fill(`Z ${marker}`);
  await skills.getByRole('button', { name: 'Sačuvaj' }).click();
  await waitFor(() => delayed);
  await interests.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await interests.getByLabel('Naziv interesovanja').fill(`A ${marker}`);
  await interests.getByRole('button', { name: 'Sačuvaj' }).click();
  await interests.getByText(`A ${marker}`).waitFor();
  releaseSkill();
  await skills.getByText(`Z ${marker}`).waitFor();
  if (!await interests.getByText(`A ${marker}`).isVisible()) throw new Error('Završetak vještine je uklonio ranije sačuvano interesovanje.');
  await page.unroute('**/api/student/cv/skills');

  await skills.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await skills.getByLabel('Naziv vještine').fill(`A ${marker}`);
  await skills.getByRole('button', { name: 'Sačuvaj' }).click();
  await skills.getByText(`A ${marker}`).waitFor();
  const names = await skills.locator('.simple-item strong').allTextContents();
  if (names.join('|') !== [...names].sort((a, b) => a.localeCompare(b)).join('|')) throw new Error('Vještine nisu ostale u redoslijedu backenda.');

  let releaseFailure;
  let failureStarted = false;
  const failedResponse = new Promise((resolve) => { releaseFailure = resolve; });
  await page.route('**/api/student/cv/interests', async (route) => {
    if (route.request().method() !== 'POST') return route.continue();
    failureStarted = true;
    await failedResponse;
    await route.fulfill({ status: 400, contentType: 'application/json', body: JSON.stringify({ error: 'Simulirana greška provjere.' }) });
  });
  await interests.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await interests.getByLabel('Naziv interesovanja').fill(`400 ${marker}`);
  await interests.getByRole('button', { name: 'Sačuvaj' }).click();
  await waitFor(() => failureStarted);
  if (!await interests.getByLabel('Naziv interesovanja').isDisabled()) throw new Error('Forma nije blokirana tokom neuspjelog snimanja.');
  releaseFailure();
  await interests.getByText('Simulirana greška provjere.').waitFor();
  if (await interests.getByLabel('Naziv interesovanja').isDisabled() || await interests.getByLabel('Naziv interesovanja').inputValue() !== `400 ${marker}`) throw new Error('400 nije ponovo omogućio polje sa postojećim unosom.');
  await interests.getByRole('button', { name: 'Odustani' }).click();
  await page.unroute('**/api/student/cv/interests');

  await skills.getByRole('button', { name: 'Dodaj', exact: true }).click();
  await skills.getByLabel('Naziv vještine').fill(`A ${marker}`);
  await skills.getByRole('button', { name: 'Sačuvaj' }).click();
  await skills.getByText('Vještina već postoji u CV-u.').waitFor();
  if (await skills.getByLabel('Naziv vještine').inputValue() !== `A ${marker}`) throw new Error('409 je izgubio unos.');
  await skills.getByRole('button', { name: 'Odustani' }).click();

  let delayedGet = false;
  let releaseGet;
  const getResponse = new Promise((resolve) => { releaseGet = resolve; });
  await page.route('**/api/student/cv', async (route) => {
    if (route.request().method() !== 'GET' || delayedGet) return route.continue();
    delayedGet = true;
    await getResponse;
    await route.fulfill({ status: 401, contentType: 'application/json', body: JSON.stringify({ error: 'Sesija je istekla.' }) });
  });
  await page.getByRole('button', { name: 'Osvježi CV' }).click();
  await waitFor(() => delayedGet);
  await page.getByRole('button', { name: 'Odjava' }).click();
  await page.getByRole('heading', { name: 'Studentske prakse Student' }).waitFor();
  await login(page, process.env.CV_SMOKE_OTHER_USERNAME, process.env.CV_SMOKE_OTHER_PASSWORD);
  await page.getByRole('button', { name: 'Moj CV' }).click();
  releaseGet();
  await page.getByText('Nema unesenih vještina.').waitFor();
  if (await page.getByText(marker).count()) throw new Error('Zakašnjeli 401 je uticao na prikaz CV-a prethodnog studenta.');
  await page.getByRole('button', { name: 'Odjava' }).waitFor();
  await page.unroute('**/api/student/cv');

  let stalePdfStarted = false;
  let releaseStalePdf;
  const stalePdfResponse = new Promise((resolve) => { releaseStalePdf = resolve; });
  await page.route('**/api/student/cv/pdf', async (route) => {
    if (stalePdfStarted) return route.continue();
    stalePdfStarted = true;
    await stalePdfResponse;
    await route.fulfill({ status: 401, contentType: 'application/json', body: JSON.stringify({ error: 'Sesija je istekla.' }) });
  });
  await page.getByRole('button', { name: 'Preuzmi PDF' }).click();
  await waitFor(() => stalePdfStarted);
  await page.getByRole('button', { name: 'Odjava' }).click();
  await page.getByRole('heading', { name: 'Studentske prakse Student' }).waitFor();
  await login(page, process.env.CV_SMOKE_STUDENT_USERNAME, process.env.CV_SMOKE_STUDENT_PASSWORD);
  await page.getByRole('button', { name: 'Moj CV' }).click();
  await page.getByRole('heading', { name: 'Moj CV' }).waitFor();
  releaseStalePdf();
  await page.waitForTimeout(100);
  if (await page.getByText('Sesija je istekla.').count() || await page.locator('#username').count()) {
    throw new Error('Zakašnjeli PDF odgovor prethodne sesije je uticao na novu prijavu.');
  }
  await page.getByRole('button', { name: 'Preuzmi PDF' }).waitFor();
  await page.unroute('**/api/student/cv/pdf');
  if (errors.length) throw new Error(`Runtime greške: ${JSON.stringify(errors)}`);
  process.stdout.write('CV regresioni browser test je prošao.\n');
  await context.close();
} finally {
  await browser.close();
}
