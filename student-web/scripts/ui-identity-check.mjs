import { chromium } from 'playwright-core';
import { mkdir } from 'node:fs/promises';
const browser = await chromium.launch({ executablePath: 'C:/Program Files/Google/Chrome/Application/chrome.exe', headless: true });
const output = '../tmp/ui-identity/after';
await mkdir(output, { recursive: true });
const roles = [
  ['student', 'http://localhost:5173', 'demo.student', process.env.UI_STUDENT_PASSWORD],
  ['company', 'http://localhost:8081/company-web', 'demo.company.alpha', process.env.UI_COMPANY_PASSWORD],
  ['faculty', 'http://localhost:8081/faculty-web', 'demo.faculty', process.env.UI_FACULTY_PASSWORD]
];
async function fits(page, label) {
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth > innerWidth);
  if (overflow) throw new Error(`Horizontalno prelivanje: ${label}`);
}
try {
  for (const [role, base, username, password] of roles) {
    const context = await browser.newContext({ viewport: { width: 1366, height: 900 } });
    const page = await context.newPage();
    const loginUrl = base + (role === 'student' ? '/' : '/login');
    await page.goto(loginUrl);
    await page.locator('.login-panel').waitFor();
    for (const width of [1366, 768, 390]) {
      await page.setViewportSize({ width, height: width === 390 ? 844 : 900 });
      await fits(page, `${role} login ${width}`);
      await page.screenshot({ path: `${output}/${role}-login-${width}.png`, fullPage: true });
    }
    await page.locator('#username').fill(username);
    await page.locator('#password').fill('IncorrectFixtureOnly!');
    const buttonBeforeError = await page.getByRole('button', { name: 'Prijava', exact: true }).boundingBox();
    await page.getByRole('button', { name: 'Prijava', exact: true }).click();
    await page.locator('.login-messages .error').waitFor();
    const buttonAfterError = await page.getByRole('button', { name: 'Prijava', exact: true }).boundingBox();
    if (Math.abs(buttonBeforeError.y - buttonAfterError.y) > 2) throw new Error(`Pomjeranje forme nakon greške: ${role}`);
    await fits(page, `${role} greška`);
    await page.locator('#password').fill(password);
    await page.getByRole('button', { name: 'Prijava', exact: true }).click();
    await page.locator('nav').waitFor();
    if (role !== 'student') {
      const paths = role === 'company' ? ['/internships', '/applications', '/placements', '/password', '/internships/new']
        : ['/companies', '/students', '/internships', '/placements', '/students/form', '/students/import', '/companies/new'];
      const expected = role === 'company' ? 4 : 4;
      for (const path of paths) {
        await page.goto(base + path);
        if (await page.locator('nav a').count() !== expected) throw new Error(`Nepotpuna navigacija: ${role} ${path}`);
        if (await page.locator('nav [aria-current="page"]').count() !== 1) throw new Error(`Aktivno stanje: ${path}`);
        if (role === 'company' && !await page.getByRole('link', { name: 'Promjena lozinke', exact: true }).count()) throw new Error('Nedostaje promjena lozinke');
        for (const width of [1366, 768, 390]) {
          await page.setViewportSize({ width, height: width === 390 ? 844 : 900 });
          await fits(page, `${role} ${path} ${width}`);
        }
      }
      await page.goto(base + (role === 'company' ? '/applications' : '/students'));
      const detail = page.locator('a').filter({ hasText: /^Detalji$/ }).first();
      if (role === 'faculty' && await detail.count()) {
        await detail.click();
        if (await page.locator('nav [aria-current="page"]').count() !== 1) throw new Error('Aktivno stanje detalja');
        await page.goto(base + '/students');
      }
    } else {
      for (const name of ['Moje prijave', 'Dnevnik', 'Moj CV', 'Oglasi']) {
        await page.getByRole('button', { name, exact: true }).click();
        if (await page.locator('nav button').count() !== 5) throw new Error('Studentska navigacija');
        if (await page.locator('nav [aria-current="page"]').count() !== 1) throw new Error('Aktivno stanje studenta');
      }
    }
    for (const width of [1366, 768, 390]) {
      await page.setViewportSize({ width, height: width === 390 ? 844 : 900 });
      await fits(page, `${role} unutrašnji ${width}`);
      await page.screenshot({ path: `${output}/${role}-inside-${width}.png`, fullPage: true });
    }
    await page.getByRole('button', { name: 'Odjava', exact: true }).click();
    await page.locator('.login-panel').waitFor();
    console.log(JSON.stringify({ role, login: true, error: true, navigation: true, logout: true, widths: [390, 768, 1366] }));
    await context.close();
  }
} finally { await browser.close(); }
