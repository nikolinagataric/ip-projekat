import { useCallback, useEffect, useRef, useState } from 'react';
import {
  createExperience, createInterest, createQualification, createSkill,
  deleteExperience, deleteInterest, deleteQualification, deleteSkill,
  deleteStudentPhoto, studentCv, studentPhoto, updateExperience, updateInterest,
  studentCvPdf, updateQualification, updateSkill, updateStudentProfile, uploadStudentPhoto
} from './api.js';

const emptyProfile = { firstName: '', lastName: '', email: '', phoneNumber: '', address: '', dateOfBirth: '' };
const emptyQualification = { qualificationType: 'EDUCATION', institutionName: '', title: '', startDate: '', endDate: '', description: '' };
const emptyExperience = { experienceType: 'WORK', organizationName: '', positionTitle: '', startDate: '', endDate: '', description: '' };
const emptySkill = { skillName: '', proficiencyLevel: '' };
const emptyInterest = { interestName: '' };
const emailPattern = /^\S+@\S+\.\S+$/;

function todayInSarajevo() {
  const parts = new Intl.DateTimeFormat('en-CA', { timeZone: 'Europe/Sarajevo', year: 'numeric', month: '2-digit', day: '2-digit' }).formatToParts(new Date());
  const values = Object.fromEntries(parts.filter((part) => part.type !== 'literal').map((part) => [part.type, part.value]));
  return `${values.year}-${values.month}-${values.day}`;
}

function optional(value) { return value.trim() || null; }
function same(left, right) { return JSON.stringify(left) === JSON.stringify(right); }
function message(error) {
  if (!error.status) return 'Mrežna veza trenutno nije dostupna. Pokušajte ponovo.';
  if (error.status === 404) return 'Stavka više ne postoji. Osvježite CV prije nastavka.';
  if (error.status === 403) return 'Ovu izmjenu nije moguće potvrditi. Osvježite stranicu i pokušajte ponovo.';
  return error.message || 'Izmjenu trenutno nije moguće sačuvati.';
}
function replace(items, item, id, sorter) {
  const exists = items.some((current) => current[id] === item[id]);
  return sorter(exists ? items.map((current) => current[id] === item[id] ? item : current) : [...items, item]);
}
function sortTemporal(items, id) { return [...items].sort((a, b) => b.startDate.localeCompare(a.startDate) || b[id] - a[id]); }
function sortNamed(items, name, id) { return [...items].sort((a, b) => a[name].localeCompare(b[name]) || a[id] - b[id]); }

function FormMessage({ error, notice }) {
  return <>{error && <p className="error" role="alert">{error}</p>}{notice && <p className="notice" role="status">{notice}</p>}</>;
}
function FormButtons({ busy, onCancel, saveText = 'Sačuvaj' }) {
  return <div className="form-actions"><button disabled={busy}>{busy ? 'Čuvanje…' : saveText}</button><button type="button" className="secondary" onClick={onCancel} disabled={busy}>Odustani</button></div>;
}
function SectionHeader({ title, onAdd, busy }) {
  return <div className="cv-section-heading"><h2>{title}</h2><button type="button" onClick={onAdd} disabled={busy}>{busy ? 'Sačekajte…' : 'Dodaj'}</button></div>;
}

// Ovdje prikazujem i uređujem lične podatke u CV-u.
function ProfileSection({ profile, onSaved, refreshHeader, onSessionExpired, register, current }) {
  const [editing, setEditing] = useState(false);
  const [form, setForm] = useState(emptyProfile);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);
  const initial = { firstName: profile.firstName, lastName: profile.lastName, email: profile.email, phoneNumber: profile.phoneNumber || '', address: profile.address || '', dateOfBirth: profile.dateOfBirth || '' };
  const dirty = editing && !same(form, initial);

  useEffect(() => {
    if (!editing) setForm(initial);
  }, [profile, editing]);
  useEffect(() => {
    register('profile', { dirty, busy, discard: () => { setEditing(false); setError(''); setNotice(''); } });
    return () => register('profile', null);
  }, [busy, dirty, register]);

  async function save(event) {
    event.preventDefault();
    const firstName = form.firstName.trim();
    const lastName = form.lastName.trim();
    const email = form.email.trim();
    if (!firstName || !lastName || !emailPattern.test(email)) { setError('Unesite ime, prezime i ispravnu email adresu.'); return; }
    if (form.dateOfBirth && form.dateOfBirth > todayInSarajevo()) { setError('Datum rođenja ne može biti u budućnosti.'); return; }
    setBusy(true); setError(''); setNotice('');
    try {
      const saved = await updateStudentProfile({ firstName, lastName, email, phoneNumber: optional(form.phoneNumber), address: optional(form.address), dateOfBirth: form.dateOfBirth || null });
      if (!current()) return;
      onSaved(saved); setEditing(false);
      try {
        await refreshHeader();
        if (current()) setNotice('Podaci su sačuvani.');
      } catch (refreshError) {
        if (!current()) return;
        if (refreshError.status === 401) onSessionExpired();
        else setNotice('Podaci su sačuvani, ali zaglavlje nije osvježeno. Osvježite stranicu prije nastavka.');
      }
    } catch (saveError) {
      if (!current()) return;
      if (saveError.status === 401) onSessionExpired(); else setError(message(saveError));
    } finally { if (current()) setBusy(false); }
  }

  return <section className="cv-section">
    <div className="cv-section-heading">
      <h2>Osnovni podaci</h2>
      {!editing && <button type="button" onClick={() => {
        setError('');
        setNotice('');
        setEditing(true);
      }}>Uredi podatke</button>}
    </div>
    <FormMessage error={error} notice={notice} />
    {editing ? <form className="cv-form" onSubmit={save} noValidate>
      <fieldset disabled={busy}>
        <div className="form-grid">
      <label>Ime<input value={form.firstName} maxLength="100" onChange={(event) => setForm({ ...form, firstName: event.target.value })} /></label>
      <label>Prezime<input value={form.lastName} maxLength="100" onChange={(event) => setForm({ ...form, lastName: event.target.value })} /></label>
      <label>Email<input type="email" value={form.email} maxLength="254" onChange={(event) => setForm({ ...form, email: event.target.value })} /></label>
      <label>Broj telefona<input value={form.phoneNumber} maxLength="50" onChange={(event) => setForm({ ...form, phoneNumber: event.target.value })} /></label>
      <label>Adresa<input value={form.address} maxLength="300" onChange={(event) => setForm({ ...form, address: event.target.value })} /></label>
      <label>Datum rođenja<input type="date" value={form.dateOfBirth} max={todayInSarajevo()} onChange={(event) => setForm({ ...form, dateOfBirth: event.target.value })} /></label>
        </div>
        <p className="read-only">Broj indeksa: {profile.indexNumber}</p>
        <FormButtons busy={busy} onCancel={() => { setEditing(false); setError(''); }} saveText="Sačuvaj podatke" />
      </fieldset>
    </form> : <dl className="cv-details">
      <dt>Broj indeksa</dt><dd>{profile.indexNumber}</dd>
      <dt>Ime i prezime</dt><dd>{profile.firstName} {profile.lastName}</dd>
      <dt>Email</dt><dd>{profile.email}</dd>
      <dt>Telefon</dt><dd>{profile.phoneNumber || 'Nije navedeno.'}</dd>
      <dt>Adresa</dt><dd>{profile.address || 'Nije navedena.'}</dd>
      <dt>Datum rođenja</dt><dd>{profile.dateOfBirth || 'Nije naveden.'}</dd>
    </dl>}
  </section>;
}

// Ovo je forma za unos obrazovanja, obuke ili druge kvalifikacije.
function QualificationForm({ draft, setDraft, save, cancel, busy, error }) {
  const form = draft.form;
  function change(name, value) { setDraft({ ...draft, form: { ...form, [name]: value }, validation: '' }); }
  function submit(event) {
    event.preventDefault();
    if (!form.institutionName.trim() || !form.title.trim() || !form.startDate) { setDraft({ ...draft, validation: 'Ustanova, naziv i početak su obavezni.' }); return; }
    if (form.endDate && form.endDate < form.startDate) { setDraft({ ...draft, validation: 'Završetak ne može biti prije početka.' }); return; }
    if (form.description.length > 10000) { setDraft({ ...draft, validation: 'Opis može imati najviše 10000 znakova.' }); return; }
    save({ qualificationType: form.qualificationType, institutionName: form.institutionName.trim(), title: form.title.trim(), startDate: form.startDate, endDate: form.endDate || null, description: optional(form.description) });
  }
  return <form className="cv-form" onSubmit={submit} noValidate>
    <fieldset disabled={busy}>
      <FormMessage error={draft.validation || error} />
      <div className="form-grid">
    <label>Tip<select value={form.qualificationType} onChange={(event) => change('qualificationType', event.target.value)}><option value="EDUCATION">Obrazovanje</option><option value="TRAINING">Usavršavanje</option></select></label>
    <label>Ustanova<input value={form.institutionName} maxLength="200" onChange={(event) => change('institutionName', event.target.value)} /></label>
    <label>Naziv programa ili obuke<input value={form.title} maxLength="200" onChange={(event) => change('title', event.target.value)} /></label>
    <label>Početak<input type="date" value={form.startDate} onChange={(event) => change('startDate', event.target.value)} /></label>
    <label>Završetak<input type="date" value={form.endDate} onChange={(event) => change('endDate', event.target.value)} /></label>
      </div>
      <label className="wide-field">Opis<textarea value={form.description} maxLength="10000" onChange={(event) => change('description', event.target.value)} /></label>
      <FormButtons busy={busy} onCancel={cancel} />
    </fieldset>
  </form>;
}

// Ovdje prikazujem kvalifikacije i obrađujem njihovo dodavanje, izmjenu i brisanje.
function QualificationsSection({ items, updateItems, onSessionExpired, register, current }) {
  const [draft, setDraft] = useState(null); const [error, setError] = useState(''); const [busy, setBusy] = useState(false);
  const dirty = Boolean(draft && !same(draft.form, draft.initial));
  useEffect(() => { register('qualifications', { dirty, busy, discard: () => { setDraft(null); setError(''); } }); return () => register('qualifications', null); }, [busy, dirty, register]);
  function replaceDraft(message) {
    if (busy) { setError('Sačekajte da se snimanje završi prije druge izmjene.'); return false; }
    if (dirty && !window.confirm(message)) return false;
    setDraft(null); setError(''); return true;
  }
  function add() {
    if (!replaceDraft('Postoje neposlate izmjene kvalifikacije. Odbaciti ih?')) return;
    setDraft({ mode: 'add', id: null, form: { ...emptyQualification }, initial: { ...emptyQualification }, validation: '' });
  }
  function edit(item) {
    if (!replaceDraft('Postoje neposlate izmjene kvalifikacije. Odbaciti ih?')) return;
    const form = { ...item, endDate: item.endDate || '', description: item.description || '' };
    setDraft({ mode: 'edit', id: item.qualificationId, form, initial: form, validation: '' });
  }
  async function save(body) {
    const active = draft;
    setBusy(true); setError('');
    try {
      const result = active.mode === 'add' ? await createQualification(body) : await updateQualification(active.id, body);
      if (!current()) return;
      updateItems((list) => replace(list, result, 'qualificationId', (next) => sortTemporal(next, 'qualificationId')));
      setDraft(null);
    } catch (saveError) {
      if (!current()) return;
      if (saveError.status === 401) onSessionExpired(); else setError(message(saveError));
    } finally { if (current()) setBusy(false); }
  }
  async function remove(id) {
    if (busy || !window.confirm('Obrisati ovu kvalifikaciju?')) return;
    setBusy(true); setError('');
    try { await deleteQualification(id); if (current()) updateItems((list) => list.filter((item) => item.qualificationId !== id)); }
    catch (deleteError) { if (current()) { if (deleteError.status === 401) onSessionExpired(); else setError(message(deleteError)); } }
    finally { if (current()) setBusy(false); }
  }
  return <section className="cv-section"><SectionHeader title="Obrazovanje i usavršavanje" onAdd={add} busy={busy} /><FormMessage error={error} />
    {draft && <QualificationForm draft={draft} setDraft={setDraft} save={save} cancel={() => { setDraft(null); setError(''); }} busy={busy} error={error} />}
    {!draft && items.length === 0 && <p className="empty">Nema unesenih kvalifikacija. <button type="button" className="text-button" onClick={add}>Dodajte kvalifikaciju.</button></p>}
    {items.map((item) => draft?.mode === 'edit' && draft.id === item.qualificationId ? null : <article className="cv-item" key={item.qualificationId}><div><p className="item-type">{item.qualificationType === 'EDUCATION' ? 'Obrazovanje' : 'Usavršavanje'}</p><h3>{item.title}</h3><p>{item.institutionName}</p><p className="muted">{item.startDate} – {item.endDate || 'U toku'}</p>{item.description && <p className="preserve">{item.description}</p>}</div><div className="item-actions"><button type="button" className="secondary" onClick={() => edit(item)} disabled={busy}>Uredi</button><button type="button" onClick={() => remove(item.qualificationId)} disabled={busy}>Obriši</button></div></article>)}
  </section>;
}

// Ovo je forma za unos jednog iskustva, s periodom i opisom rada.
function ExperienceForm({ draft, setDraft, save, cancel, busy, error }) {
  const form = draft.form;
  function change(name, value) { setDraft({ ...draft, form: { ...form, [name]: value }, validation: '' }); }
  function submit(event) {
    event.preventDefault();
    if (!form.organizationName.trim() || !form.positionTitle.trim() || !form.startDate) { setDraft({ ...draft, validation: 'Organizacija, pozicija i početak su obavezni.' }); return; }
    if (form.endDate && form.endDate < form.startDate) { setDraft({ ...draft, validation: 'Završetak ne može biti prije početka.' }); return; }
    if (form.description.length > 10000) { setDraft({ ...draft, validation: 'Opis može imati najviše 10000 znakova.' }); return; }
    save({ experienceType: form.experienceType, organizationName: form.organizationName.trim(), positionTitle: form.positionTitle.trim(), startDate: form.startDate, endDate: form.endDate || null, description: optional(form.description) });
  }
  return <form className="cv-form" onSubmit={submit} noValidate>
    <fieldset disabled={busy}>
      <FormMessage error={draft.validation || error} />
      <div className="form-grid">
    <label>Tip<select value={form.experienceType} onChange={(event) => change('experienceType', event.target.value)}><option value="WORK">Radno iskustvo</option><option value="INTERNSHIP">Prethodna praksa</option></select></label>
    <label>Organizacija<input value={form.organizationName} maxLength="200" onChange={(event) => change('organizationName', event.target.value)} /></label>
    <label>Pozicija<input value={form.positionTitle} maxLength="200" onChange={(event) => change('positionTitle', event.target.value)} /></label>
    <label>Početak<input type="date" value={form.startDate} onChange={(event) => change('startDate', event.target.value)} /></label>
    <label>Završetak<input type="date" value={form.endDate} onChange={(event) => change('endDate', event.target.value)} /></label>
      </div>
      <label className="wide-field">Opis<textarea value={form.description} maxLength="10000" onChange={(event) => change('description', event.target.value)} /></label>
      <FormButtons busy={busy} onCancel={cancel} />
    </fieldset>
  </form>;
}

// Ovdje prikazujem iskustva i obrađujem njihovo dodavanje, izmjenu i brisanje.
function ExperiencesSection({ items, updateItems, onSessionExpired, register, current }) {
  const [draft, setDraft] = useState(null); const [error, setError] = useState(''); const [busy, setBusy] = useState(false);
  const dirty = Boolean(draft && !same(draft.form, draft.initial));
  useEffect(() => { register('experiences', { dirty, busy, discard: () => { setDraft(null); setError(''); } }); return () => register('experiences', null); }, [busy, dirty, register]);
  function replaceDraft(message) {
    if (busy) { setError('Sačekajte da se snimanje završi prije druge izmjene.'); return false; }
    if (dirty && !window.confirm(message)) return false;
    setDraft(null); setError(''); return true;
  }
  function add() {
    if (!replaceDraft('Postoje neposlate izmjene iskustva. Odbaciti ih?')) return;
    setDraft({ mode: 'add', id: null, form: { ...emptyExperience }, initial: { ...emptyExperience }, validation: '' });
  }
  function edit(item) {
    if (!replaceDraft('Postoje neposlate izmjene iskustva. Odbaciti ih?')) return;
    const form = { ...item, endDate: item.endDate || '', description: item.description || '' };
    setDraft({ mode: 'edit', id: item.experienceId, form, initial: form, validation: '' });
  }
  async function save(body) {
    const active = draft;
    setBusy(true); setError('');
    try {
      const result = active.mode === 'add' ? await createExperience(body) : await updateExperience(active.id, body);
      if (!current()) return;
      updateItems((list) => replace(list, result, 'experienceId', (next) => sortTemporal(next, 'experienceId')));
      setDraft(null);
    } catch (saveError) {
      if (!current()) return;
      if (saveError.status === 401) onSessionExpired(); else setError(message(saveError));
    } finally { if (current()) setBusy(false); }
  }
  async function remove(id) {
    if (busy || !window.confirm('Obrisati ovo iskustvo?')) return;
    setBusy(true); setError('');
    try { await deleteExperience(id); if (current()) updateItems((list) => list.filter((item) => item.experienceId !== id)); }
    catch (deleteError) { if (current()) { if (deleteError.status === 401) onSessionExpired(); else setError(message(deleteError)); } }
    finally { if (current()) setBusy(false); }
  }
  return <section className="cv-section"><SectionHeader title="Radno iskustvo i prethodne prakse" onAdd={add} busy={busy} /><FormMessage error={error} />
    {draft && <ExperienceForm draft={draft} setDraft={setDraft} save={save} cancel={() => { setDraft(null); setError(''); }} busy={busy} error={error} />}
    {!draft && items.length === 0 && <p className="empty">Nema unesenog iskustva. <button type="button" className="text-button" onClick={add}>Dodajte iskustvo.</button></p>}
    {items.map((item) => draft?.mode === 'edit' && draft.id === item.experienceId ? null : <article className="cv-item" key={item.experienceId}><div><p className="item-type">{item.experienceType === 'WORK' ? 'Radno iskustvo' : 'Prethodna praksa'}</p><h3>{item.positionTitle}</h3><p>{item.organizationName}</p><p className="muted">{item.startDate} – {item.endDate || 'U toku'}</p>{item.description && <p className="preserve">{item.description}</p>}</div><div className="item-actions"><button type="button" className="secondary" onClick={() => edit(item)} disabled={busy}>Uredi</button><button type="button" onClick={() => remove(item.experienceId)} disabled={busy}>Obriši</button></div></article>)}
  </section>;
}

// Ovdje unosim i mijenjam vještine i nivo znanja.
function SkillsSection({ items, updateItems, onSessionExpired, register, current }) {
  const [draft, setDraft] = useState(null); const [error, setError] = useState(''); const [busy, setBusy] = useState(false);
  const dirty = Boolean(draft && !same(draft.form, draft.initial));
  useEffect(() => { register('skills', { dirty, busy, discard: () => { setDraft(null); setError(''); } }); return () => register('skills', null); }, [busy, dirty, register]);
  function replaceDraft(message) {
    if (busy) { setError('Sačekajte da se snimanje završi prije druge izmjene.'); return false; }
    if (dirty && !window.confirm(message)) return false;
    setDraft(null); setError(''); return true;
  }
  function add() {
    if (replaceDraft('Postoje neposlate izmjene vještine. Odbaciti ih?')) {
      setDraft({ mode: 'add', id: null, form: { ...emptySkill }, initial: { ...emptySkill } });
    }
  }
  function edit(item) {
    if (!replaceDraft('Postoje neposlate izmjene vještine. Odbaciti ih?')) return;
    const form = { ...item, proficiencyLevel: item.proficiencyLevel || '' };
    setDraft({ mode: 'edit', id: item.skillId, form, initial: form });
  }
  async function save(event) {
    event.preventDefault();
    if (!draft.form.skillName.trim()) { setError('Naziv vještine je obavezan.'); return; }
    const active = draft;
    setBusy(true); setError('');
    try {
      const body = { skillName: active.form.skillName.trim(), proficiencyLevel: optional(active.form.proficiencyLevel) };
      const result = active.mode === 'add' ? await createSkill(body) : await updateSkill(active.id, body);
      if (!current()) return;
      updateItems((list) => replace(list, result, 'skillId', (next) => sortNamed(next, 'skillName', 'skillId')));
      setDraft(null);
    } catch (saveError) {
      if (!current()) return;
      if (saveError.status === 401) onSessionExpired(); else setError(message(saveError));
    } finally { if (current()) setBusy(false); }
  }
  async function remove(id) {
    if (busy || !window.confirm('Obrisati ovu vještinu?')) return;
    setBusy(true); setError('');
    try { await deleteSkill(id); if (current()) updateItems((list) => list.filter((item) => item.skillId !== id)); }
    catch (deleteError) { if (current()) { if (deleteError.status === 401) onSessionExpired(); else setError(message(deleteError)); } }
    finally { if (current()) setBusy(false); }
  }
  return <section className="cv-section"><SectionHeader title="Vještine" onAdd={add} busy={busy} /><FormMessage error={error} />
    {draft && <form className="cv-form compact-form" onSubmit={save} noValidate>
      <fieldset disabled={busy}>
        <div className="form-grid">
          <label>Naziv vještine<input value={draft.form.skillName} maxLength="150" onChange={(event) => setDraft({ ...draft, form: { ...draft.form, skillName: event.target.value } })} /></label>
          <label>Nivo znanja<input value={draft.form.proficiencyLevel} maxLength="50" onChange={(event) => setDraft({ ...draft, form: { ...draft.form, proficiencyLevel: event.target.value } })} /></label>
        </div>
        <FormButtons busy={busy} onCancel={() => { setDraft(null); setError(''); }} />
      </fieldset>
    </form>}
    {!draft && items.length === 0 && <p className="empty">Nema unesenih vještina. <button type="button" className="text-button" onClick={add}>Dodajte vještinu.</button></p>}
    <div className="simple-list">{items.map((item) => draft?.mode === 'edit' && draft.id === item.skillId ? null : <article className="simple-item" key={item.skillId}><div><strong>{item.skillName}</strong>{item.proficiencyLevel && <span className="muted"> — {item.proficiencyLevel}</span>}</div><div className="item-actions"><button type="button" className="secondary" onClick={() => edit(item)} disabled={busy}>Uredi</button><button type="button" onClick={() => remove(item.skillId)} disabled={busy}>Obriši</button></div></article>)}</div>
  </section>;
}

// Ovdje unosim i mijenjam interesovanja koja student želi pokazati u CV-u.
function InterestsSection({ items, updateItems, onSessionExpired, register, current }) {
  const [draft, setDraft] = useState(null); const [error, setError] = useState(''); const [busy, setBusy] = useState(false);
  const dirty = Boolean(draft && !same(draft.form, draft.initial));
  useEffect(() => { register('interests', { dirty, busy, discard: () => { setDraft(null); setError(''); } }); return () => register('interests', null); }, [busy, dirty, register]);
  function replaceDraft(message) {
    if (busy) { setError('Sačekajte da se snimanje završi prije druge izmjene.'); return false; }
    if (dirty && !window.confirm(message)) return false;
    setDraft(null); setError(''); return true;
  }
  function add() {
    if (replaceDraft('Postoje neposlate izmjene interesovanja. Odbaciti ih?')) {
      setDraft({ mode: 'add', id: null, form: { ...emptyInterest }, initial: { ...emptyInterest } });
    }
  }
  function edit(item) {
    if (!replaceDraft('Postoje neposlate izmjene interesovanja. Odbaciti ih?')) return;
    const form = { ...item };
    setDraft({ mode: 'edit', id: item.interestId, form, initial: form });
  }
  async function save(event) {
    event.preventDefault();
    if (!draft.form.interestName.trim()) { setError('Naziv interesovanja je obavezan.'); return; }
    const active = draft;
    setBusy(true); setError('');
    try {
      const body = { interestName: active.form.interestName.trim() };
      const result = active.mode === 'add' ? await createInterest(body) : await updateInterest(active.id, body);
      if (!current()) return;
      updateItems((list) => replace(list, result, 'interestId', (next) => sortNamed(next, 'interestName', 'interestId')));
      setDraft(null);
    } catch (saveError) {
      if (!current()) return;
      if (saveError.status === 401) onSessionExpired(); else setError(message(saveError));
    } finally { if (current()) setBusy(false); }
  }
  async function remove(id) {
    if (busy || !window.confirm('Obrisati ovo interesovanje?')) return;
    setBusy(true); setError('');
    try { await deleteInterest(id); if (current()) updateItems((list) => list.filter((item) => item.interestId !== id)); }
    catch (deleteError) { if (current()) { if (deleteError.status === 401) onSessionExpired(); else setError(message(deleteError)); } }
    finally { if (current()) setBusy(false); }
  }
  return <section className="cv-section"><SectionHeader title="Interesovanja" onAdd={add} busy={busy} /><FormMessage error={error} />
    {draft && <form className="cv-form compact-form" onSubmit={save} noValidate>
      <fieldset disabled={busy}>
        <label>Naziv interesovanja<input value={draft.form.interestName} maxLength="150" onChange={(event) => setDraft({ ...draft, form: { ...draft.form, interestName: event.target.value } })} /></label>
        <FormButtons busy={busy} onCancel={() => { setDraft(null); setError(''); }} />
      </fieldset>
    </form>}
    {!draft && items.length === 0 && <p className="empty">Nema unesenih interesovanja. <button type="button" className="text-button" onClick={add}>Dodajte interesovanje.</button></p>}
    <div className="simple-list">{items.map((item) => draft?.mode === 'edit' && draft.id === item.interestId ? null : <article className="simple-item" key={item.interestId}><strong>{item.interestName}</strong><div className="item-actions"><button type="button" className="secondary" onClick={() => edit(item)} disabled={busy}>Uredi</button><button type="button" onClick={() => remove(item.interestId)} disabled={busy}>Obriši</button></div></article>)}</div>
  </section>;
}

// Ovdje prikazujem postojeću fotografiju i obrađujem izbor, slanje i uklanjanje slike.
function PhotoSection({ hasPhoto, onPhotoChanged, onSessionExpired, register, current }) {
  const [selectedFile, setSelectedFile] = useState(null);
  const [previewUrl, setPreviewUrl] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const imageUrl = useRef(null);
  const photoRequest = useRef(0);
  const selected = useRef(false);
  const hasPhotoRef = useRef(hasPhoto);
  const photoChangedRef = useRef(onPhotoChanged);
  const sessionExpiredRef = useRef(onSessionExpired);

  useEffect(() => { hasPhotoRef.current = hasPhoto; }, [hasPhoto]);
  useEffect(() => { photoChangedRef.current = onPhotoChanged; }, [onPhotoChanged]);
  useEffect(() => { sessionExpiredRef.current = onSessionExpired; }, [onSessionExpired]);

  const releaseUrl = useCallback(() => {
    if (imageUrl.current) URL.revokeObjectURL(imageUrl.current);
    imageUrl.current = null;
  }, []);

  const loadPhoto = useCallback(async () => {
    if (!hasPhotoRef.current || selected.current) return;
    const request = ++photoRequest.current;
    try {
      const blob = await studentPhoto();
      if (!current() || request !== photoRequest.current || selected.current) return;
      releaseUrl();
      imageUrl.current = URL.createObjectURL(blob);
      setPreviewUrl(imageUrl.current);
    } catch (loadError) {
      if (!current() || request !== photoRequest.current || selected.current) return;
      if (loadError.status === 401) sessionExpiredRef.current();
      else if (loadError.status === 404) photoChangedRef.current(false);
      else setError('Fotografiju trenutno nije moguće učitati.');
    }
  }, [current, releaseUrl]);

  useEffect(() => {
    if (hasPhoto) {
      void loadPhoto();
      return;
    }
    photoRequest.current += 1;
    releaseUrl();
    setPreviewUrl(null);
  }, [hasPhoto, loadPhoto, releaseUrl]);
  useEffect(() => () => { photoRequest.current += 1; releaseUrl(); }, [releaseUrl]);
  useEffect(() => {
    register('photo', {
      dirty: selectedFile !== null,
      busy,
      discard: () => {
        setSelectedFile(null);
        selected.current = false;
        photoRequest.current += 1;
        setPreviewUrl(null);
        releaseUrl();
        setError('');
        void loadPhoto();
      }
    });
    return () => register('photo', null);
  }, [busy, loadPhoto, register, releaseUrl, selectedFile]);

  function selectFile(event) {
    const file = event.target.files?.[0];
    if (!file) return;
    if (!['image/jpeg', 'image/png'].includes(file.type) || file.size > 5 * 1024 * 1024) {
      setError('Izaberite JPEG ili PNG fotografiju do 5 MiB.');
      event.target.value = '';
      return;
    }
    releaseUrl();
    photoRequest.current += 1;
    selected.current = true;
    imageUrl.current = URL.createObjectURL(file);
    setPreviewUrl(imageUrl.current);
    setSelectedFile(file);
    setError('');
  }

  function cancelSelection() {
    releaseUrl();
    photoRequest.current += 1;
    selected.current = false;
    setPreviewUrl(null);
    setSelectedFile(null);
    setError('');
    void loadPhoto();
  }

  async function savePhoto() {
    if (!selectedFile) return;
    setBusy(true);
    setError('');
    try {
      await uploadStudentPhoto(selectedFile);
      if (!current()) return;
      setSelectedFile(null);
      selected.current = false;
      photoRequest.current += 1;
      onPhotoChanged(true);
    } catch (saveError) {
      if (!current()) return;
      if (saveError.status === 401) onSessionExpired(); else setError(message(saveError));
    } finally { if (current()) setBusy(false); }
  }

  async function removePhoto() {
    if (busy || !window.confirm('Ukloniti fotografiju?')) return;
    setBusy(true);
    setError('');
    try {
      await deleteStudentPhoto();
      if (!current()) return;
      releaseUrl();
      photoRequest.current += 1;
      selected.current = false;
      setPreviewUrl(null);
      onPhotoChanged(false);
    } catch (removeError) {
      if (!current()) return;
      if (removeError.status === 401) onSessionExpired(); else setError(message(removeError));
    } finally { if (current()) setBusy(false); }
  }

  return <section className="cv-section photo-section">
    <div className="cv-section-heading"><h2>Fotografija</h2></div>
    <FormMessage error={error} />
    {previewUrl ? <img className="cv-photo" src={previewUrl} alt="Fotografija studenta" /> : <p className="empty">Fotografija nije dodana.</p>}
    <p className="muted">Dozvoljeni su JPEG i PNG formati, do 5 MiB.</p>
    <fieldset disabled={busy} className="photo-controls">
      <label>Izaberite fotografiju<input type="file" accept="image/jpeg,image/png" onChange={selectFile} /></label>
      {selectedFile && <><button type="button" onClick={savePhoto}>Sačuvaj fotografiju</button><button type="button" className="secondary" onClick={cancelSelection}>Odustani</button></>}
      {hasPhoto && !selectedFile && <button type="button" onClick={removePhoto}>Ukloni fotografiju</button>}
    </fieldset>
  </section>;
}

// Ovdje sastavljam cijeli ekran CV-a i pratim neposlate izmjene kroz njegove sekcije.
export default function CvPage({ onDirtyChange, onGuardChange, onProfileSaved, onSessionExpired }) {
  const [cv, setCv] = useState(null); const [loading, setLoading] = useState(true); const [error, setError] = useState(''); const [hasDirty, setHasDirty] = useState(false);
  const [hasPendingMutation, setHasPendingMutation] = useState(false);
  const [pdfBusy, setPdfBusy] = useState(false);
  const [pdfError, setPdfError] = useState('');
  const sectionStates = useRef({}); const requestId = useRef(0); const downloadRequestId = useRef(0); const downloadUrls = useRef(new Set()); const mounted = useRef(true);
  const sessionExpired = useRef(onSessionExpired);
  const current = useCallback(() => mounted.current, []);
  useEffect(() => { sessionExpired.current = onSessionExpired; }, [onSessionExpired]);
  const register = useCallback((section, state) => {
    if (state) sectionStates.current[section] = state; else delete sectionStates.current[section];
    const entries = Object.values(sectionStates.current);
    const dirty = entries.some((entry) => entry.dirty);
    setHasDirty(dirty); onDirtyChange(dirty);
    setHasPendingMutation(entries.some((entry) => entry.busy));
  }, [onDirtyChange]);
  const confirmDiscard = useCallback((text) => {
    const states = Object.values(sectionStates.current);
    if (states.some((state) => state.busy)) { window.alert('Sačekajte da se snimanje završi prije napuštanja CV-a.'); return false; }
    if (!states.some((state) => state.dirty)) return true;
    if (!window.confirm(text)) return false;
    states.forEach((state) => state.discard());
    return true;
  }, []);
  useEffect(() => { onGuardChange(confirmDiscard); return () => onGuardChange(null); }, [confirmDiscard, onGuardChange]);
  useEffect(() => { if (!hasDirty) return undefined; const warn = (event) => { event.preventDefault(); event.returnValue = ''; }; window.addEventListener('beforeunload', warn); return () => window.removeEventListener('beforeunload', warn); }, [hasDirty]);
  const load = useCallback(async () => {
    const id = ++requestId.current; setLoading(true); setError('');
    try { const result = await studentCv(); if (mounted.current && id === requestId.current) setCv(result); }
    catch (loadError) { if (!mounted.current || id !== requestId.current) return; if (loadError.status === 401) sessionExpired.current(); else setError('CV trenutno nije moguće učitati. Pokušajte ponovo.'); }
    finally { if (mounted.current && id === requestId.current) setLoading(false); }
  }, []);
  useEffect(() => {
    mounted.current = true;
    load();
    return () => {
      mounted.current = false;
      requestId.current += 1;
      downloadRequestId.current += 1;
      downloadUrls.current.forEach((url) => URL.revokeObjectURL(url));
      downloadUrls.current.clear();
      onDirtyChange(false);
    };
  }, [load, onDirtyChange]);
  function refresh() { if (confirmDiscard('Postoje neposlate izmjene CV-a. Odbaciti ih i osvježiti CV?')) load(); }
  // Ovdje preuzimam PDF sačuvanog CV-a i pokrećem preuzimanje u browseru.
  async function downloadPdf() {
    if (pdfBusy || hasPendingMutation) return;
    const downloadId = ++downloadRequestId.current;
    setPdfBusy(true);
    setPdfError('');
    try {
      const pdf = await studentCvPdf();
      if (!current() || downloadId !== downloadRequestId.current) return;
      const url = URL.createObjectURL(pdf);
      downloadUrls.current.add(url);
      const link = document.createElement('a');
      link.href = url;
      link.download = 'cv.pdf';
      link.style.display = 'none';
      document.body.append(link);
      link.click();
      link.remove();
      window.setTimeout(() => {
        URL.revokeObjectURL(url);
        downloadUrls.current.delete(url);
      }, 1000);
    } catch (downloadError) {
      if (!current() || downloadId !== downloadRequestId.current) return;
      if (downloadError.status === 401) sessionExpired.current();
      else setPdfError(downloadError.message || 'PDF trenutno nije moguće preuzeti. Pokušajte ponovo.');
    } finally {
      if (current() && downloadId === downloadRequestId.current) setPdfBusy(false);
    }
  }
  function updateCollection(name, updater) { setCv((value) => value ? { ...value, [name]: updater(value[name]) } : value); }
  const updatePhoto = useCallback((hasPhoto) => {
    setCv((value) => value ? { ...value, hasPhoto } : value);
  }, []);
  if (loading) return <section className="card"><p aria-live="polite">Učitavanje CV-a…</p></section>;
  if (error) return <section className="card"><div className="error" role="alert"><p>{error}</p><button type="button" onClick={load}>Pokušaj ponovo</button></div></section>;
  if (!cv) return null;
  return <section className="card cv-page">
    <div className="cv-title">
      <div><h1>Moj CV</h1><p className="muted">PDF sadrži posljednje sačuvane podatke.</p></div>
      <div className="cv-title-actions">
        <button type="button" onClick={downloadPdf} disabled={pdfBusy || hasPendingMutation}>{pdfBusy ? 'Preuzimanje…' : 'Preuzmi PDF'}</button>
        <button type="button" className="secondary" onClick={refresh}>Osvježi CV</button>
      </div>
    </div>
    <FormMessage error={pdfError} />
    <div className="cv-personal-grid">
    <ProfileSection profile={cv.profile} onSaved={(profile) => setCv((value) => value ? { ...value, profile } : value)} refreshHeader={onProfileSaved} onSessionExpired={onSessionExpired} register={register} current={current} />
    <PhotoSection hasPhoto={cv.hasPhoto} onPhotoChanged={updatePhoto} onSessionExpired={onSessionExpired} register={register} current={current} />
    </div>
    <QualificationsSection items={cv.qualifications} updateItems={(updater) => updateCollection('qualifications', updater)} onSessionExpired={onSessionExpired} register={register} current={current} />
    <ExperiencesSection items={cv.experiences} updateItems={(updater) => updateCollection('experiences', updater)} onSessionExpired={onSessionExpired} register={register} current={current} />
    <SkillsSection items={cv.skills} updateItems={(updater) => updateCollection('skills', updater)} onSessionExpired={onSessionExpired} register={register} current={current} />
    <InterestsSection items={cv.interests} updateItems={(updater) => updateCollection('interests', updater)} onSessionExpired={onSessionExpired} register={register} current={current} />
  </section>;
}
