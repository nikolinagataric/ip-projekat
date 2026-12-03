const apiBaseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

// Odavde šaljem zahtjeve studentske aplikacije backendu uz sesijski kolačić.
export async function request(path, options = {}) {
  const response = await fetch(`${apiBaseUrl}${path}`, {
    credentials: 'include',
    ...options
  });
  return response;
}

export async function readJson(response) {
  const body = await response.json().catch(() => null);
  if (!response.ok) {
    const error = new Error(body?.error || 'Zahtjev nije uspio.');
    error.status = response.status;
    throw error;
  }
  return body;
}

// Ovdje uzimam token koji šaljem uz zahtjeve koji mijenjaju podatke.
export async function fetchCsrf() {
  return readJson(await request('/api/auth/csrf'));
}

// Odavde šaljem zahtjev za izračun AI preporuka.
export async function recommendations() {
  const csrf = await fetchCsrf();
  return readJson(await request('/api/student/recommendations', {
    method: 'POST', headers: { [csrf.headerName]: csrf.token }
  }));
}

export async function login(username, password) {
  const csrf = await fetchCsrf();
  const body = new URLSearchParams({ username, password });
  const response = await request('/api/auth/login', {
    method: 'POST',
    headers: {
      [csrf.headerName]: csrf.token,
      'Content-Type': 'application/x-www-form-urlencoded'
    },
    body
  });
  const user = await readJson(response);
  const refreshedCsrf = await fetchCsrf();
  return { user, csrf: refreshedCsrf };
}

export async function logout() {
  const csrf = await fetchCsrf();
  const response = await request('/api/auth/logout', {
    method: 'POST',
    headers: { [csrf.headerName]: csrf.token }
  });
  await readJson(response);
  try {
    return await fetchCsrf();
  } catch {
    return null;
  }
}

export async function currentUser() {
  return readJson(await request('/api/auth/me'));
}

export async function filterOptions() {
  const companiesRequest = request('/api/student/companies');
  const technologiesRequest = request('/api/technologies');
  const [companies, technologies] = await Promise.all([
    companiesRequest.then(readJson),
    technologiesRequest.then(readJson)
  ]);
  return { companies, technologies };
}

// Ovdje sastavljam zahtjev za stranicu oglasa sa studentskim filterima.
export async function internships(page, filters, signal) {
  const parameters = new URLSearchParams({ page: String(page), size: '20' });
  if (filters.query) {
    parameters.set('q', filters.query);
  }
  if (filters.companyId) {
    parameters.set('companyId', filters.companyId);
  }
  if (filters.technologyId) {
    parameters.set('technologyId', filters.technologyId);
  }
  return readJson(await request(`/api/student/internships?${parameters}`, { signal }));
}

export async function internship(internshipId, signal) {
  return readJson(await request(`/api/student/internships/${internshipId}`, { signal }));
}

export async function studentCv(signal) {
  return readJson(await request('/api/student/cv', { signal }));
}

// Ovdje preuzimam PDF sa backenda kao datoteku.
export async function studentCvPdf(signal) {
  const response = await request('/api/student/cv/pdf', { signal });
  if (!response.ok) {
    const body = await response.json().catch(() => null);
    const error = new Error(body?.error || 'PDF trenutno nije moguće preuzeti. Pokušajte ponovo.');
    error.status = response.status;
    throw error;
  }
  if (!response.headers.get('content-type')?.toLowerCase().startsWith('application/pdf')) {
    throw new Error('Preuzeti odgovor nije ispravan PDF. Pokušajte ponovo.');
  }
  return response.blob();
}

async function changeCv(path, method, body) {
  const csrf = await fetchCsrf();
  const response = await request(path, {
    method,
    headers: {
      [csrf.headerName]: csrf.token,
      ...(body === undefined ? {} : { 'Content-Type': 'application/json' })
    },
    ...(body === undefined ? {} : { body: JSON.stringify(body) })
  });
  if (response.status === 204) {
    return null;
  }
  return readJson(response);
}

async function changeApplication(path, method, body) {
  const csrf = await fetchCsrf();
  const response = await request(path, {
    method,
    headers: {
      [csrf.headerName]: csrf.token,
      ...(body === undefined ? {} : { 'Content-Type': 'application/json' })
    },
    ...(body === undefined ? {} : { body: JSON.stringify(body) })
  });
  return readJson(response);
}

export function applyForInternship(internshipId) {
  return changeApplication(`/api/student/internships/${internshipId}/applications`, 'POST');
}

// Ovdje dohvatam moje prijave uz stranicu i opcione filtere.
export function studentApplications(page = 0, status = '', query = '') {
  const parameters = new URLSearchParams({ page: String(page), size: '10' });
  if (status) parameters.set('status', status);
  if (query) parameters.set('q', query);
  return request(`/api/student/applications?${parameters}`).then(readJson);
}

export async function studentApplication(applicationId) {
  const detail = await readJson(await request(`/api/student/applications/${applicationId}`));
  return detail.application;
}

export function studentPlacements(page = 0, query = '') {
  const parameters = new URLSearchParams({ page: String(page), size: '20' });
  if (query) parameters.set('q', query);
  return request(`/api/student/placements?${parameters}`).then(readJson);
}

export function weeklyLogs(placementId) {
  return request(`/api/student/placements/${placementId}/weekly-logs`).then(readJson);
}

export function studentEvaluations(placementId) {
  return request(`/api/student/placements/${placementId}/evaluations`).then(readJson);
}

export function createWeeklyLog(placementId, weeklyLog) {
  return changeApplication(`/api/student/placements/${placementId}/weekly-logs`, 'POST', weeklyLog);
}

export function updateWeeklyLog(weeklyLogId, weeklyLog) {
  return changeApplication(`/api/student/placements/weekly-logs/${weeklyLogId}`, 'PUT', weeklyLog);
}

export function updateStudentProfile(profile) {
  return changeCv('/api/student/cv/profile', 'PUT', profile);
}

export async function studentPhoto() {
  const response = await request('/api/student/cv/photo');
  if (!response.ok) {
    const error = new Error(response.status === 404 ? 'Fotografija nije pronađena.' : 'Fotografiju nije moguće učitati.');
    error.status = response.status;
    throw error;
  }
  return response.blob();
}

// Ovdje šaljem izabranu fotografiju kao datoteku iz forme.
export async function uploadStudentPhoto(file) {
  const csrf = await fetchCsrf();
  const form = new FormData();
  form.append('file', file);
  const response = await request('/api/student/cv/photo', {
    method: 'PUT',
    headers: { [csrf.headerName]: csrf.token },
    body: form
  });
  if (!response.ok) return readJson(response);
}

export function deleteStudentPhoto() {
  return changeCv('/api/student/cv/photo', 'DELETE');
}

export function createQualification(qualification) {
  return changeCv('/api/student/cv/qualifications', 'POST', qualification);
}

export function updateQualification(qualificationId, qualification) {
  return changeCv(`/api/student/cv/qualifications/${qualificationId}`, 'PUT', qualification);
}

export function deleteQualification(qualificationId) {
  return changeCv(`/api/student/cv/qualifications/${qualificationId}`, 'DELETE');
}

export function createExperience(experience) {
  return changeCv('/api/student/cv/experiences', 'POST', experience);
}

export function updateExperience(experienceId, experience) {
  return changeCv(`/api/student/cv/experiences/${experienceId}`, 'PUT', experience);
}

export function deleteExperience(experienceId) {
  return changeCv(`/api/student/cv/experiences/${experienceId}`, 'DELETE');
}

export function createSkill(skill) {
  return changeCv('/api/student/cv/skills', 'POST', skill);
}

export function updateSkill(skillId, skill) {
  return changeCv(`/api/student/cv/skills/${skillId}`, 'PUT', skill);
}

export function deleteSkill(skillId) {
  return changeCv(`/api/student/cv/skills/${skillId}`, 'DELETE');
}

export function createInterest(interest) {
  return changeCv('/api/student/cv/interests', 'POST', interest);
}

export function updateInterest(interestId, interest) {
  return changeCv(`/api/student/cv/interests/${interestId}`, 'PUT', interest);
}

export function deleteInterest(interestId) {
  return changeCv(`/api/student/cv/interests/${interestId}`, 'DELETE');
}
