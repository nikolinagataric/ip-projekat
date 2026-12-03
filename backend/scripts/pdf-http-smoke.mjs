import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { resolve } from 'node:path';

const required = [
  'PDF_SMOKE_BASE_URL',
  'PDF_SMOKE_STUDENT_A_USERNAME',
  'PDF_SMOKE_STUDENT_B_USERNAME',
  'PDF_SMOKE_FACULTY_USERNAME',
  'PDF_SMOKE_COMPANY_USERNAME',
  'PDF_SMOKE_PASSWORD',
  'PDF_SMOKE_IMAGE'
];

for (const name of required) {
  if (!process.env[name]) {
    throw new Error(`Missing ${name}.`);
  }
}

const baseUrl = process.env.PDF_SMOKE_BASE_URL;
const outputDirectory = resolve(process.env.PDF_SMOKE_OUTPUT_DIRECTORY ?? 'target/pdf-http-smoke');
const image = await readFile(process.env.PDF_SMOKE_IMAGE);
const results = [];

await mkdir(outputDirectory, { recursive: true });

function expect(condition, message) {
  if (!condition) {
    throw new Error(message);
  }
}

function cookiesFrom(response) {
  const setCookies = response.headers.getSetCookie?.() ?? [response.headers.get('set-cookie')].filter(Boolean);
  return setCookies.map((value) => value.split(';', 1)[0]);
}

function createClient() {
  const cookies = new Map();

  async function request(path, options = {}) {
    const headers = new Headers(options.headers);
    if (cookies.size > 0) {
      headers.set('Cookie', [...cookies.entries()].map(([name, value]) => `${name}=${value}`).join('; '));
    }

    const response = await fetch(`${baseUrl}${path}`, { ...options, headers, redirect: 'manual' });
    for (const cookie of cookiesFrom(response)) {
      const separator = cookie.indexOf('=');
      cookies.set(cookie.slice(0, separator), cookie.slice(separator + 1));
    }
    return response;
  }

  async function login(username) {
    const csrf = await request('/api/auth/csrf');
    expect(csrf.status === 200, `CSRF status for ${username}: ${csrf.status}`);
    const csrfInfo = await csrf.json();
    const response = await request('/api/auth/login', {
      method: 'POST',
      headers: {
        [csrfInfo.headerName]: csrfInfo.token,
        'Content-Type': 'application/x-www-form-urlencoded'
      },
      body: new URLSearchParams({ username, password: process.env.PDF_SMOKE_PASSWORD })
    });
    expect(response.status === 200, `Login status for ${username}: ${response.status}`);
    const refreshedCsrf = await request('/api/auth/csrf');
    expect(refreshedCsrf.status === 200, `Refreshed CSRF status for ${username}: ${refreshedCsrf.status}`);
    return refreshedCsrf.json();
  }

  async function json(path, csrfInfo, body) {
    const response = await request(path, {
      method: 'POST',
      headers: { [csrfInfo.headerName]: csrfInfo.token, 'Content-Type': 'application/json' },
      body: JSON.stringify(body)
    });
    expect(response.status === 201, `POST ${path}: ${response.status}`);
    return response.json();
  }

  async function putJson(path, csrfInfo, body) {
    const response = await request(path, {
      method: 'PUT',
      headers: { [csrfInfo.headerName]: csrfInfo.token, 'Content-Type': 'application/json' },
      body: JSON.stringify(body)
    });
    expect(response.status === 200, `PUT ${path}: ${response.status}`);
    return response.json();
  }

  async function pdf(path, fileName) {
    const response = await request(path);
    expect(response.status === 200, `GET ${path}: ${response.status}`);
    expect(response.headers.get('content-type')?.startsWith('application/pdf'), 'PDF content type is missing.');
    expect(response.headers.get('content-disposition')?.includes('attachment'), 'PDF attachment header is missing.');
    expect(response.headers.get('content-disposition')?.includes('cv.pdf'), 'PDF filename is missing.');
    expect(response.headers.get('cache-control')?.includes('no-store'), 'PDF no-store header is missing.');
    const bytes = Buffer.from(await response.arrayBuffer());
    expect(bytes.subarray(0, 4).toString('ascii') === '%PDF', 'Response is not a PDF file.');
    await writeFile(resolve(outputDirectory, fileName), bytes);
    return bytes.length;
  }

  return { request, login, json, putJson, pdf };
}

const unauthenticated = await fetch(`${baseUrl}/api/student/cv/pdf`);
expect(unauthenticated.status === 401, `Unauthenticated status: ${unauthenticated.status}`);
results.push('401 without a session');

const studentA = createClient();
const csrfA = await studentA.login(process.env.PDF_SMOKE_STUDENT_A_USERNAME);
await studentA.pdf('/api/student/cv/pdf', 'empty.pdf');
results.push('empty CV without a photo');

await studentA.putJson('/api/student/cv/profile', csrfA, {
  firstName: 'Ana Čović',
  lastName: 'Žunić Šehić',
  email: 'pdf-http-a@example.test',
  phoneNumber: '+387 61 123 456',
  address: 'Ulica đurđevka 7, Sarajevo',
  dateOfBirth: '2001-05-14'
});
await studentA.json('/api/student/cv/qualifications', csrfA, {
  qualificationType: 'EDUCATION',
  institutionName: 'Elektrotehnički fakultet',
  title: 'Računarstvo i informatika',
  startDate: '2020-10-01',
  endDate: null,
  description: 'Studij sa predmetima iz razvoja softvera.'
});
const marker = 'KRAJ-DUGOG-OPISA-ČĆŽŠĐ';
const longDescription = `${'Dugačak opis rada sa dijakriticima čćžšđ. '.repeat(250)}`
  .slice(0, 10000 - marker.length) + marker;
await studentA.json('/api/student/cv/qualifications', csrfA, {
  qualificationType: 'TRAINING',
  institutionName: 'Centar za stručno usavršavanje',
  title: 'Program sa dugim opisom',
  startDate: '2024-01-10',
  endDate: '2024-02-10',
  description: longDescription
});
await studentA.json('/api/student/cv/experiences', csrfA, {
  experienceType: 'WORK',
  organizationName: 'Razvojna kompanija',
  positionTitle: 'Pripravnik',
  startDate: '2024-03-01',
  endDate: '2024-06-01',
  description: 'Razvoj web aplikacija i rad u timu.'
});
await studentA.json('/api/student/cv/skills', csrfA, {
  skillName: `${'DUGA-OZNAKA-'.repeat(20)}VJEŠTINA`.slice(0, 150),
  proficiencyLevel: 'Napredno'
});
await studentA.json('/api/student/cv/interests', csrfA, { interestName: 'Otvoreni softver' });
await studentA.pdf('/api/student/cv/pdf', 'without-photo.pdf');
await studentA.pdf('/api/student/cv/pdf?studentId=2&path=other', 'own-cv-with-query.pdf');
results.push('all four sections, diacritics, long description and a long skill with level');

const form = new FormData();
form.append('file', new Blob([image], { type: 'image/png' }), 'pdf-http.png');
const upload = await studentA.request('/api/student/cv/photo', {
  method: 'PUT',
  headers: { [csrfA.headerName]: csrfA.token },
  body: form
});
expect(upload.status === 204, `Photo upload status: ${upload.status}`);
await studentA.pdf('/api/student/cv/pdf', 'with-photo.pdf');
results.push('same CV with uploaded PNG');

const studentB = createClient();
await studentB.login(process.env.PDF_SMOKE_STUDENT_B_USERNAME);
await studentB.pdf('/api/student/cv/pdf', 'other-student.pdf');
results.push('second student receives only own CV');

for (const [username, role] of [
  [process.env.PDF_SMOKE_FACULTY_USERNAME, 'FACULTY'],
  [process.env.PDF_SMOKE_COMPANY_USERNAME, 'COMPANY']
]) {
  const client = createClient();
  await client.login(username);
  const response = await client.request('/api/student/cv/pdf');
  expect(response.status === 403, `${role} status: ${response.status}`);
}
results.push('403 for FACULTY and COMPANY');

await writeFile(resolve(outputDirectory, 'http-report.txt'), `${results.map((result) => `PASS: ${result}`).join('\n')}\n`);
console.log(`PDF HTTP smoke passed: ${results.length} checks.`);
