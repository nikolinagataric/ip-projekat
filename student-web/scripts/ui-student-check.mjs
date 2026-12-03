import assert from 'node:assert/strict';
import { mkdir, writeFile } from 'node:fs/promises';
import { chromium } from 'playwright-core';

const password = process.env.UI_STUDENT_PASSWORD;
if (!password) throw new Error('UI_STUDENT_PASSWORD je obavezan.');
const output = '../tmp/ui-student/after';
await mkdir(output, { recursive: true });
const browser = await chromium.launch({
  executablePath: process.env.PLAYWRIGHT_CHROMIUM_PATH || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
  headless: true
});
const context = await browser.newContext({ viewport: { width: 1366, height: 950 } });
const page = await context.newPage();
const errors = [];
const checks = [];
const mutations = [];
let acceptDialog = false;
page.on('pageerror', error => errors.push(error.message));
page.on('dialog', dialog => acceptDialog ? dialog.accept() : dialog.dismiss());
page.on('request', request => {
  if (['PUT', 'DELETE', 'POST'].includes(request.method()) && !request.url().includes('/auth/')) {
    mutations.push(new URL(request.url()).pathname);
  }
});

async function nav(name) {
  await page.locator('nav').getByRole('button', { name, exact: true }).click();
}
async function shown(locator) {
  await locator.waitFor({ state: 'visible' });
}
async function shot(name) {
  await page.evaluate(() => document.fonts.ready);
  assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1), `${name}: prelivanje stranice`);
  await page.screenshot({ path: `${output}/${name}.png`, fullPage: true });
}
async function json(route, body, status = 200) {
  await route.fulfill({ status, contentType: 'application/json', body: JSON.stringify(body) });
}
function paged(items, url) {
  const pageNumber = Number(url.searchParams.get('page') || 0);
  const size = Number(url.searchParams.get('size') || 20);
  return { items: items.slice(pageNumber * size, (pageNumber + 1) * size), total: items.length, size, page: pageNumber };
}

try {
  await page.goto('http://localhost:5173');
  await page.locator('#username').fill(process.env.UI_STUDENT_USERNAME || 'demo.student');
  await page.locator('#password').fill(password);
  const loginResponse = page.waitForResponse(response => response.url().endsWith('/api/auth/login'));
  await page.getByRole('button', { name: 'Prijava', exact: true }).click();
  assert.equal((await loginResponse).status(), 200);
  await shown(page.getByRole('heading', { name: 'Dostupni oglasi za praksu' }));
  await shown(page.locator('.total'));
  const filtered = page.waitForResponse(response => response.url().includes('/internships?') && new URL(response.url()).searchParams.get('q') === 'UI provjera bez pogodaka');
  await page.locator('#query').fill('UI provjera bez pogodaka');
  await page.getByRole('button', { name: 'Primijeni', exact: true }).click();
  assert.equal((await filtered).status(), 200);
  await shown(page.locator('.empty'));
  await shot('real-empty-internships-1366');
  checks.push('Stvarni API: prijava, pretraga bez pogodaka i prazna lista oglasa.');
  await nav('Moje prijave');
  await shown(page.locator('.empty'));
  assert.equal(await page.locator('#application-status').inputValue(), '');
  assert.equal(await page.locator('.error').count(), 0);
  await nav('Moj CV');
  await page.getByRole('button', { name: 'Uredi podatke', exact: true }).click();
  const originalName = await page.getByLabel('Ime', { exact: true }).inputValue();
  await page.getByLabel('Ime', { exact: true }).fill('Neposlati vizuelni unos');
  await nav('Oglasi');
  assert.equal(await page.getByLabel('Ime', { exact: true }).inputValue(), 'Neposlati vizuelni unos');
  await page.getByRole('button', { name: 'Odustani', exact: true }).click();
  await page.getByRole('button', { name: 'Uredi podatke', exact: true }).click();
  assert.equal(await page.getByLabel('Ime', { exact: true }).inputValue(), originalName);
  await page.getByLabel('Ime', { exact: true }).fill('');
  await page.getByRole('button', { name: 'Sačuvaj podatke', exact: true }).click();
  await shown(page.getByRole('alert'));
  await shot('real-cv-validation-1366');
  await page.getByRole('button', { name: 'Odustani', exact: true }).click();
  await nav('Dnevnik');
  await shown(page.locator('.empty'));
  checks.push('Stvarni API: sve prijave podrazumijevano, CV uređivanje/validacija/odustajanje, odbijeno napuštanje neposlatog CV-a i prazan dnevnik; bez poslovnih upisa.');

  // Odavde su svi poslovni podaci i greške jasno označene lokalne simulacije.
  const internships = Array.from({ length: 21 }, (_, index) => ({
    internshipId: 9001 + index,
    title: index === 20 ? 'UI FIKCIJA — razvoj pristupačnog informacionog sistema za studentske prakse i akademsku saradnju' : `UI FIKCIJA — ${index + 1}. Razvoj web aplikacija i obrada podataka`,
    companyName: 'UI Fikcionalna kompanija za informacione tehnologije',
    companyId: 9901,
    technologies: [{ technologyId: 1, name: 'Java' }, { technologyId: 2, name: 'Spring' }, { technologyId: 3, name: 'React' }],
    periodStartDate: '2026-11-18', periodEndDate: '2026-12-11', applicationDeadline: '2026-11-17',
    description: 'Fikcionalni oglas za lokalnu vizuelnu provjeru.\nRad na pristupačnom studentskom portalu, uz pregled koda i mentorsku podršku. Tekst sadrži <primjer>, & i „navodnike“.',
    requirements: 'Poznavanje Java jezika i osnova SQL-a.\nSpremnost za timski rad i dokumentovanje odluka.',
    restrictions: 'Za studente završnih godina.'
  }));
  const applications = Array.from({ length: 11 }, (_, index) => ({
    applicationId: 9101 + index, internshipTitle: internships[index].title,
    companyName: internships[index].companyName,
    status: ['PENDING', 'ACCEPTED', 'REJECTED'][index % 3],
    periodStartDate: '2026-11-18', periodEndDate: '2026-12-11', appliedAt: '2026-11-16T10:15:00',
    decisionAt: index % 3 ? '2026-11-17T10:00:00' : null
  }));
  const placements = Array.from({ length: 21 }, (_, index) => ({
    placementId: 9201 + index, internshipTitle: internships[index].title,
    companyName: internships[index].companyName, periodStartDate: '2026-11-18', periodEndDate: '2026-12-11'
  }));
  const logs = [{ weeklyLogId: 9301, weekStartDate: '2026-11-16', activities: 'UI FIKCIJA — Upoznavanje projekta i pregled zadataka.', learnings: 'Postupak pregleda koda i osnove pristupačnosti.', obstacles: 'Razjašnjavanje zahtjeva sa mentorom.' }];
  const seen = [];
  let recommendationFailure = false;
  await page.route('**/api/**', async route => {
    const url = new URL(route.request().url());
    const path = url.pathname;
    seen.push(path + url.search);
    if (path === '/api/student/companies') return json(route, [{ companyId: 9901, companyName: internships[0].companyName }]);
    if (path === '/api/student/internships') {
      const query = url.searchParams.get('q') || '';
      return json(route, paged(query === 'bez-pogodaka' ? [] : internships, url));
    }
    if (/^\/api\/student\/internships\/\d+$/.test(path)) return json(route, internships.find(item => item.internshipId === Number(path.split('/').at(-1))));
    if (path === '/api/student/applications') {
      const status = url.searchParams.get('status');
      return json(route, paged(status ? applications.filter(item => item.status === status) : applications, url));
    }
    if (/^\/api\/student\/applications\/\d+$/.test(path)) return json(route, { application: applications.find(item => item.applicationId === Number(path.split('/').at(-1))) });
    if (path === '/api/student/placements') return json(route, paged(placements, url));
    if (path.endsWith('/weekly-logs')) return json(route, logs);
    if (path.endsWith('/evaluations')) return json(route, {
      studentName: 'UI Fikcionalni Student', companyName: placements[0].companyName,
      internshipTitle: placements.find(item => item.placementId === Number(path.split('/').at(-2))).internshipTitle, periodStartDate: '2026-11-18', periodEndDate: '2026-12-11',
      companyEvaluation: { grade: 5, comment: 'UI FIKCIJA — Samostalno i pažljivo urađeni zadaci.', updatedAt: '2026-12-12T12:00:00' },
      facultyEvaluation: null
    });
    if (path === '/api/student/cv' && route.request().method() === 'GET') {
      const response = await route.fetch();
      const cv = await response.json();
      return json(route, { ...cv,
        qualifications: [{ qualificationId: 9401, qualificationType: 'EDUCATION', institutionName: 'UI Fikcionalni fakultet', title: 'Računarstvo i informatika — osnovne studije', startDate: '2023-10-01', endDate: null, description: 'Fikcionalni zapis za vizuelnu provjeru strukturisanog CV-a.' }],
        experiences: [{ experienceId: 9501, experienceType: 'WORK', organizationName: 'UI Fikcionalna organizacija', positionTitle: 'Razvoj studentskog informacionog sistema', startDate: '2026-06-01', endDate: '2026-08-01', description: 'Rad na obrascima i provjera pristupačnosti.' }],
        skills: [{ skillId: 9601, skillName: 'Java i SQL', proficiencyLevel: 'Srednji nivo' }],
        interests: [{ interestId: 9701, interestName: 'Pristupačne web aplikacije' }]
      });
    }
    if (path === '/api/student/recommendations') return recommendationFailure
      ? json(route, { error: 'Simulirana mrežna greška: preporuke trenutno nisu dostupne.' }, 503)
      : json(route, internships.slice(0, 3).map((item, index) => ({ ...item, score: .94 - index * .08, explanation: 'UI FIKCIJA — Praksa se povezuje sa znanjem Java jezika i SQL-a iz sačuvanog CV-a. Mentorski rad omogućava primjenu tih znanja na razvoju web sistema.' })));
    if (!['GET', 'OPTIONS'].includes(route.request().method()) && !path.startsWith('/api/auth/')) {
      throw new Error(`Neočekivan poslovni upis: ${path}`);
    }
    return route.continue();
  });

  for (const width of [1366, 768, 390]) {
    console.log(`Provjera ${width}px…`);
    await page.setViewportSize({ width, height: 950 });
    await nav('Oglasi');
    if (await page.getByRole('button', { name: 'Nazad na oglase', exact: true }).count()) {
      await page.getByRole('button', { name: 'Nazad na oglase', exact: true }).click();
    }
    await page.getByRole('button', { name: 'Očisti', exact: true }).click();
    await shown(page.locator('tbody tr').first());
    await page.locator('#query').focus();
    assert(await page.locator('#query').evaluate(element => getComputedStyle(element).outlineStyle !== 'none'));
    await page.keyboard.press('Tab');
    assert.equal(await page.evaluate(() => document.activeElement.id), 'company');
    assert(await page.locator('#company').evaluate(element => getComputedStyle(element).outlineStyle !== 'none'));
    if (width < 1000) {
      const table = page.getByRole('region', { name: 'Dostupni oglasi', exact: true });
      await table.focus();
      await Promise.all([
        table.evaluate(element => new Promise(resolve => element.addEventListener('scrollend', () => resolve(), { once: true }))),
        page.keyboard.press('ArrowRight')
      ]);
      assert(await table.evaluate(element => element.scrollLeft > 0));
      assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1));
      await table.evaluate(element => element.scrollTo({ left: 0, behavior: 'instant' }));
      await page.waitForFunction(() => document.querySelector('.table-wrap').scrollLeft === 0);
      await page.locator('#company').focus();
    }
    await shot(`oglasi-${width}`);
    await page.locator('#query').fill('UI');
    await page.getByRole('button', { name: 'Primijeni', exact: true }).click();
    await shown(page.locator('tbody tr').first());
    await page.getByRole('button', { name: 'Sljedeća', exact: true }).click();
    await shown(page.getByText('Stranica 2', { exact: true }));
    assert(seen.some(url => url.includes('/internships?page=1') && url.includes('q=UI')));
    await page.locator('tbody .title-link').first().click();
    await shown(page.getByRole('heading', { name: internships[20].title, exact: true }));
    assert.equal(await page.getByRole('heading', { level: 1 }).count(), 1);
    await shot(`oglas-detalj-${width}`);
    await page.getByRole('button', { name: 'Prijavi se', exact: true }).click();
    assert.equal(await page.getByRole('button', { name: 'Već ste prijavljeni', exact: true }).count(), 0);
    await page.getByRole('button', { name: 'Nazad na oglase', exact: true }).click();
    await shown(page.getByText('Stranica 2', { exact: true }));
    await page.getByRole('button', { name: 'Očisti', exact: true }).click();
    await page.locator('#query').fill('bez-pogodaka');
    await page.getByRole('button', { name: 'Primijeni', exact: true }).click();
    await shown(page.locator('.empty'));
    await shot(`oglasi-prazno-${width}`);

    await nav('Moje prijave');
    await shown(page.locator('.status-accepted').first());
    await shown(page.locator('.status-rejected').first());
    await shot(`prijave-${width}`);
    await page.locator('#application-status').selectOption('REJECTED');
    await shown(page.locator('.status-rejected').first());
    assert.equal(await page.locator('.status-accepted').count(), 0);
    await page.locator('#application-status').selectOption('');
    await shown(page.locator('.status-accepted').first());
    await page.getByRole('button', { name: 'Sljedeća', exact: true }).click();
    await shown(page.getByText('Stranica 2', { exact: true }));
    await page.locator('tbody .title-link').first().click();
    await shown(page.getByRole('button', { name: 'Nazad na prijave', exact: true }));
    await shot(`prijava-detalj-${width}`);
    await page.getByRole('button', { name: 'Nazad na prijave', exact: true }).click();
    await shown(page.getByText('Stranica 2', { exact: true }));

    await nav('Moj CV');
    await shown(page.getByRole('heading', { name: 'Osnovni podaci', exact: true }));
    await shot(`cv-${width}`);
    await page.getByRole('button', { name: 'Uredi podatke', exact: true }).click();
    await page.getByLabel('Ime', { exact: true }).fill('UI neposlati unos');
    await shot(`cv-uredjivanje-${width}`);
    await page.getByRole('button', { name: 'Odustani', exact: true }).click();

    await nav('Dnevnik');
    await shown(page.locator('tbody .title-link').first());
    await page.getByRole('button', { name: 'Sljedeća', exact: true }).click();
    await shown(page.getByText('Stranica 2', { exact: true }));
    await shot(`dnevnik-lista-${width}`);
    await page.locator('tbody .title-link').first().click();
    await shown(page.locator('.week-list button').first());
    await page.locator('.week-list button').first().click();
    await shown(page.getByLabel('Aktivnosti (obavezno)'));
    await shot(`dnevnik-${width}`);
    await page.getByLabel('Šta sam naučio/la').fill('UI neposlata izmjena — provjera očuvanja teksta.');
    await page.getByRole('button', { name: 'Promijeni praksu', exact: true }).click();
    assert.equal(await page.getByLabel('Šta sam naučio/la').inputValue(), 'UI neposlata izmjena — provjera očuvanja teksta.');
    await shot(`dnevnik-neposlato-${width}`);
    acceptDialog = true;
    await page.getByRole('button', { name: 'Promijeni praksu', exact: true }).click();
    acceptDialog = false;
    await shown(page.getByText('Stranica 2', { exact: true }));

    acceptDialog = true;
    await nav('Preporuke');
    acceptDialog = false;
    recommendationFailure = true;
    await page.getByRole('button', { name: 'Prikaži preporuke', exact: true }).click();
    await shown(page.getByRole('alert'));
    await shot(`preporuke-greska-${width}`);
    recommendationFailure = false;
    await page.getByRole('button', { name: 'Prikaži preporuke', exact: true }).click();
    await shown(page.locator('.recommendation-card').first());
    await shot(`preporuke-${width}`);
    await page.getByRole('button', { name: 'Pogledaj oglas', exact: true }).first().click();
    await shown(page.getByRole('heading', { name: internships[0].title, exact: true }));
    checks.push(`Simulacije ${width}px: filteri, druge stranice i povratak oglasa/prijava/dnevnika, sve oznake statusa, dugi naslovi, CV otkazivanje, neposlati dnevnik, procjene i prazan fakultetski pregled, preporuke/greška/otvaranje oglasa, fokus i prelivanje.`);
  }
  assert.equal(mutations.filter(path => path !== '/api/student/recommendations').length, 0);
  assert.deepEqual(errors, []);
  await page.unroute('**/api/**');
  await page.getByRole('button', { name: 'Odjava', exact: true }).click();
  await shown(page.getByRole('heading', { name: 'Prijava', exact: true }));
  checks.push('Stvarna odjava; bez izmjena demo podataka i bez poziva Gemini servisa.');
  await writeFile(`${output}/results.json`, JSON.stringify({ checks, browserErrors: errors, businessWrites: 0, data: 'Popunjeni prikazi i mrežna greška su Playwright simulacije, bez MySQL fixture podataka.' }, null, 2));
  console.log(JSON.stringify({ passed: checks.length, checks }, null, 2));
} finally {
  await context.close();
  await browser.close();
}
