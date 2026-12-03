import { useEffect, useRef, useState } from 'react';
import {
  applyForInternship,
  currentUser,
  filterOptions,
  internship,
  internships,
  login,
  logout,
  recommendations,
  studentApplication,
  studentApplications,
  studentEvaluations,
  studentPlacements,
  weeklyLogs,
  createWeeklyLog,
  updateWeeklyLog
} from './api.js';
import CvPage from './CvPage.jsx';

const emptyFilters = { query: '', companyId: '', technologyId: '' };

function formatDate(value) {
  if (!value) return '';
  return new Intl.DateTimeFormat('sr-Latn-BA', { dateStyle: 'medium' })
    .format(new Date(`${value}T12:00:00`));
}

// Ovdje pretvaram status prijave iz backenda u oznaku koju student vidi.
function ApplicationStatus({ status }) {
  return <span className={`status-badge status-${status.toLowerCase()}`}>{applicationStatus[status]}</span>;
}

// Ovdje pokrećem preporuke i prikazujem ocjene, obrazloženja i link do oglasa.
function RecommendationsPage({ onOpen, onSessionExpired }) {
  const [items, setItems] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const active = useRef(true);
  const pending = useRef(false);
  useEffect(() => {
    active.current = true;
    return () => { active.current = false; };
  }, []);

  async function load() {
    if (pending.current) return;
    pending.current = true;
    setLoading(true);
    setError('');
    try {
      const result = await recommendations();
      if (active.current) setItems(result);
    } catch (failure) {
      if (!active.current) return;
      if (failure.status === 401) onSessionExpired();
      else setError(failure.message || 'Preporuke trenutno nisu dostupne.');
    } finally {
      pending.current = false;
      if (active.current) setLoading(false);
    }
  }

  return <section className="card recommendations-page">
    <h1>Preporuke praksi</h1>
    <div className="recommendation-intro">
      <p>Preporuke koriste posljednji sačuvani CV. AI servis obrađuje relevantne podatke iz CV-a i oglasa.</p>
      <p className="muted">Usklađenost opisuje vezu CV-a i prakse, a ne vjerovatnoću prihvatanja.</p>
    </div>
    <button type="button" onClick={load} disabled={loading}>{loading ? 'Priprema preporuka…' : 'Prikaži preporuke'}</button>
    {error && <p className="error" role="alert">{error}</p>}
    {items && items.length === 0 && <p className="empty">Trenutno nema dostupnih preporuka.</p>}
    {items && <div className="recommendation-grid">{items.map(item => <article className="recommendation-card" key={item.internshipId}>
      <p className="recommendation-company">{item.companyName}</p>
      <h2>{item.title}</h2>
      <p className="recommendation-score"><span>Usklađenost sa CV-em</span><strong>{Math.round(item.score * 100)}%</strong></p>
      <p className="recommendation-explanation">{item.explanation}</p>
      <button type="button" className="secondary" onClick={() => onOpen(item.internshipId)}>Pogledaj oglas</button>
    </article>)}</div>}
  </section>;
}

// Ovdje prikazujem studentsku prijavu i šaljem unos glavnoj komponenti.
function LoginForm({ onLogin, busy }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const showDemoFill = import.meta.env.DEV
    && import.meta.env.VITE_PRAKSE_DEMO_LOGIN === 'true'
    && ['localhost', '127.0.0.1'].includes(window.location.hostname);

  async function submit(event) {
    event.preventDefault();
    setError('');
    if (!username.trim() || !password) {
      setError('Unesite korisničko ime i lozinku.');
      return;
    }
    if (new TextEncoder().encode(password).length > 72) {
      setError('Lozinka može imati najviše 72 UTF-8 bajta.');
      return;
    }
    try {
      await onLogin(username.trim(), password);
    } catch (loginError) {
      setError(loginError.userMessage || (loginError.status === 401
        ? 'Neispravno korisničko ime ili lozinka.'
        : 'Prijava trenutno nije dostupna. Pokušajte ponovo.'));
    }
  }

  return (
    <main className="shell login-shell">
      <section className="login-panel" aria-labelledby="login-title">
        <p className="eyebrow">Studentske prakse / Student</p>
        <h1 id="login-title">Prijava</h1>
        <div className="login-messages" aria-live="polite">{error && <p className="error" role="alert">{error}</p>}</div>
        <form onSubmit={submit} className="login-form" aria-busy={busy}>
          <label htmlFor="username">Korisničko ime</label>
          <input id="username" value={username} maxLength="100" autoComplete="username"
            onChange={(event) => setUsername(event.target.value)} required disabled={busy} />
          <label htmlFor="password">Lozinka</label>
          <input id="password" type="password" value={password} maxLength="72" autoComplete="current-password"
            onChange={(event) => setPassword(event.target.value)} required disabled={busy} />
          <button disabled={busy}>{busy ? 'Prijava u toku…' : 'Prijava'}</button>
          {showDemoFill && <button type="button" className="demo-fill" disabled={busy} onClick={() => {
            setUsername('hana.kovacevic');
            setPassword('Student!2026');
            setError('');
          }}>Popuni podatke za odbranu</button>}
        </form>
      </section>
    </main>
  );
}

// Ovdje unosim tekst pretrage i biram kompaniju i tehnologiju za prikaz oglasa.
function FilterForm({ draft, options, loading, onChange, onSubmit, onClear }) {
  return (
    <form className="filters" onSubmit={onSubmit}>
      <label className="field" htmlFor="query">Pretraga
        <input id="query" value={draft.query} maxLength="200"
          onChange={(event) => onChange({ ...draft, query: event.target.value })} />
      </label>
      <label className="field" htmlFor="company">Kompanija
        <select id="company" value={draft.companyId} disabled={loading}
          onChange={(event) => onChange({ ...draft, companyId: event.target.value })}>
          <option value="">Sve kompanije</option>
          {options.companies.map((company) => (
            <option key={company.companyId} value={company.companyId}>{company.companyName}</option>
          ))}
        </select>
      </label>
      <label className="field" htmlFor="technology">Tehnologija
        <select id="technology" value={draft.technologyId} disabled={loading}
          onChange={(event) => onChange({ ...draft, technologyId: event.target.value })}>
          <option value="">Sve tehnologije</option>
          {options.technologies.map((technology) => (
            <option key={technology.technologyId} value={technology.technologyId}>{technology.name}</option>
          ))}
        </select>
      </label>
      <div className="filter-actions">
        <button>Primijeni</button>
        <button type="button" className="secondary" onClick={onClear}>Očisti</button>
      </div>
    </form>
  );
}

// Ovdje prikazujem jednu stranicu dostupnih oglasa i kontrole straničenja.
function InternshipList({ data, page, onPageChange, filtersApplied, onOpenDetail }) {
  const hasPrevious = page > 0;
  const hasNext = (page + 1) * data.size < data.total;

  return (
    <>
      <p className="total">Ukupno dostupnih oglasa: {data.total}</p>
      {data.items.length === 0 ? (
        <p className="empty">Nema dostupnih oglasa za izabranu kombinaciju filtera.</p>
      ) : (
        <>
        <p className="table-hint">Pomjerite tabelu vodoravno za sve podatke.</p>
        <div className="table-wrap" tabIndex={0} role="region" aria-label="Dostupni oglasi">
          <table className="internship-table">
            <thead>
              <tr><th>Naslov</th><th>Kompanija</th><th>Tehnologije</th><th>Period</th><th>Rok prijave</th></tr>
            </thead>
            <tbody>
              {data.items.map((internship) => (
                <tr key={internship.internshipId}>
                  <td><button type="button" className="title-link" onClick={() => onOpenDetail(internship.internshipId)}>{internship.title}</button></td>
                  <td>{internship.companyName}</td>
                  <td><div className="technology-list">{internship.technologies.map((technology) => <span key={technology.technologyId || technology.name}>{technology.name}</span>)}</div></td>
                  <td className="date-range">{formatDate(internship.periodStartDate)}<span>– {formatDate(internship.periodEndDate)}</span></td>
                  <td className="deadline">{formatDate(internship.applicationDeadline)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        </>
      )}
      <div className="pages">
        <button type="button" onClick={() => onPageChange(page - 1, filtersApplied)} disabled={!hasPrevious}>Prethodna</button>
        <span>Stranica {page + 1}</span>
        <button type="button" onClick={() => onPageChange(page + 1, filtersApplied)} disabled={!hasNext}>Sljedeća</button>
      </div>
    </>
  );
}

const applicationStatus = {
  PENDING: 'Na čekanju',
  ACCEPTED: 'Prihvaćena',
  REJECTED: 'Odbijena'
};

// Ovdje prikazujem detalj oglasa i radnju za slanje prijave.
function InternshipDetail({ detail, loading, error, onBack, onRetry, onApply, applying, applicationMessage }) {
  return (
    <div className="detail">
      <button type="button" className="secondary" onClick={onBack}>Nazad na oglase</button>
      {loading && <p aria-live="polite">Učitavanje oglasa…</p>}
      {error && <div className="error" role="alert"><p>{error}</p>{error !== 'Oglas više nije dostupan.' && <button type="button" onClick={onRetry}>Pokušaj ponovo</button>}</div>}
      {detail && <>
        <header className="detail-heading">
          <p className="company-name">{detail.companyName}</p>
          <h1>{detail.title}</h1>
          <div className="technology-list">{detail.technologies.map((technology) => <span key={technology.technologyId || technology.name}>{technology.name}</span>)}</div>
        </header>
        <div className="internship-detail-layout">
          <div className="detail-copy">
            <section><h2>Opis prakse</h2><p className="preserve">{detail.description}</p></section>
            <section><h2>Zahtjevi</h2><p className="preserve">{detail.requirements || 'Nije navedeno.'}</p></section>
            <section><h2>Ograničenja</h2><p className="preserve">{detail.restrictions || 'Nije navedeno.'}</p></section>
          </div>
          <aside className="application-panel" aria-label="Rok i prijava na praksu">
            <dl>
              <dt>Rok prijave</dt><dd className="deadline">{formatDate(detail.applicationDeadline)}</dd>
              <dt>Period prakse</dt><dd>{formatDate(detail.periodStartDate)} – {formatDate(detail.periodEndDate)}</dd>
            </dl>
            {applicationMessage && <p className={applicationMessage.error ? 'error' : 'notice'} role="status">{applicationMessage.text}</p>}
            <button type="button" onClick={() => onApply(detail)} disabled={applying || applicationMessage?.applied}>
              {applicationMessage?.applied ? 'Već ste prijavljeni' : applying ? 'Slanje prijave…' : 'Prijavi se'}
            </button>
          </aside>
        </div>
      </>}
    </div>
  );
}

// Ovdje prikazujem sve moje prijave, uz opcione filtere i otvaranje detalja.
function ApplicationsPage({ onSessionExpired }) {
  const [status, setStatus] = useState('');
  const [searchInput, setSearchInput] = useState('');
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [selected, setSelected] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const requestId = useRef(0);

  async function load(nextPage = 0, nextStatus = status, nextQuery = query) {
    const id = ++requestId.current;
    setLoading(true);
    setError('');
    try {
      const result = await studentApplications(nextPage, nextStatus, nextQuery);
      if (id === requestId.current) {
        setData(result);
        setPage(nextPage);
      }
    } catch (loadError) {
      if (id !== requestId.current) return;
      if (loadError.status === 401) {
        onSessionExpired();
        return;
      }
      setError('Prijave trenutno nije moguće učitati. Pokušajte ponovo.');
    } finally {
      if (id === requestId.current) setLoading(false);
    }
  }

  useEffect(() => {
    load();
    return () => { requestId.current += 1; };
  }, []);

  async function open(applicationId) {
    setLoading(true);
    setError('');
    try {
      const detail = await studentApplication(applicationId);
      setSelected(detail);
    } catch (loadError) {
      if (loadError.status === 401) onSessionExpired();
      else setError('Detalj prijave trenutno nije moguće učitati. Pokušajte ponovo.');
    } finally {
      setLoading(false);
    }
  }

  if (selected) {
    return <section className="card detail">
      <button type="button" className="secondary" onClick={() => setSelected(null)}>Nazad na prijave</button>
      <h1>{selected.internshipTitle}</h1>
      <dl className="detail-list">
        <dt>Kompanija</dt><dd>{selected.companyName}</dd>
        <dt>Status</dt><dd><ApplicationStatus status={selected.status} /></dd>
        <dt>Period prakse</dt><dd>{formatDate(selected.periodStartDate)} – {formatDate(selected.periodEndDate)}</dd>
        <dt>Poslano</dt><dd>{formatEvaluationTime(selected.appliedAt)}</dd>
        {selected.decisionAt && <><dt>Odluka</dt><dd>{formatEvaluationTime(selected.decisionAt)}</dd></>}
        {selected.placement?.placementId > 0 && <><dt>Realizacija</dt><dd>Potvrđena {formatEvaluationTime(selected.placement.createdAt)}</dd></>}
      </dl>
    </section>;
  }

  const hasNext = data && (page + 1) * data.size < data.total;
  return <section className="card applications-page">
    <h1>Moje prijave</h1>
    <form className="list-search" onSubmit={(event) => {
      event.preventDefault();
      const nextQuery = searchInput.trim();
      setQuery(nextQuery);
      load(0, status, nextQuery);
    }}>
      <label className="field">Pretraga po naslovu oglasa
        <input type="search" maxLength={200} value={searchInput} onChange={(event) => setSearchInput(event.target.value)} />
      </label>
      <button>Pretraži</button>
    </form>
    <label className="field" htmlFor="application-status">Status
      <select id="application-status" value={status} onChange={(event) => {
        setStatus(event.target.value);
        load(0, event.target.value);
      }}>
        <option value="">Sve prijave</option>
        {Object.entries(applicationStatus).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
      </select>
    </label>
    {loading && <p>Učitavanje prijava…</p>}
    {error && <p className="error" role="alert">{error}</p>}
    {!loading && !error && data && (data.items.length === 0 ? <p className="empty">{query || status ? 'Nema prijava za izabrane filtere.' : 'Još nemate prijava.'}</p> : <>
      <p className="total">Ukupno prijava: {data.total}</p>
      <p className="table-hint">Pomjerite tabelu vodoravno za sve podatke.</p>
      <div className="table-wrap" tabIndex={0} role="region" aria-label="Moje prijave"><table><thead><tr><th>Oglas</th><th>Kompanija</th><th>Status</th><th>Period</th></tr></thead><tbody>
        {data.items.map((item) => <tr key={item.applicationId}>
          <td><button type="button" className="title-link" onClick={() => open(item.applicationId)}>{item.internshipTitle}</button></td>
          <td>{item.companyName}</td><td><ApplicationStatus status={item.status} /></td>
          <td className="date-range">{formatDate(item.periodStartDate)}<span>– {formatDate(item.periodEndDate)}</span></td>
        </tr>)}
      </tbody></table></div>
      <div className="pages"><button type="button" disabled={page === 0} onClick={() => load(page - 1)}>Prethodna</button>
        <span>Stranica {page + 1}</span><button type="button" disabled={!hasNext} onClick={() => load(page + 1)}>Sljedeća</button></div>
    </>)}
  </section>;
}

// Ovdje biram realizaciju i sedmicu, uređujem dnevnik i rješavam konflikt pri snimanju.
function WeeklyLogPage({ onSessionExpired, onGuardChange }) {
  const [placementPage, setPlacementPage] = useState(null);
  const [searchInput, setSearchInput] = useState('');
  const [query, setQuery] = useState('');
  const [placementPageNumber, setPlacementPageNumber] = useState(0);
  const [placementError, setPlacementError] = useState('');
  const [selected, setSelected] = useState(null);
  const [logs, setLogs] = useState([]);
  const [evaluations, setEvaluations] = useState(null);
  const [week, setWeek] = useState('');
  const [form, setForm] = useState({ activities: '', learnings: '', obstacles: '' });
  const [initialForm, setInitialForm] = useState({ activities: '', learnings: '', obstacles: '' });
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);
  const [logsLoading, setLogsLoading] = useState(false);
  const [message, setMessage] = useState('');
  const [conflictLog, setConflictLog] = useState(null);
  const [conflictRefreshNeeded, setConflictRefreshNeeded] = useState(false);
  const [savedRefreshNeeded, setSavedRefreshNeeded] = useState(false);
  const requestId = useRef(0);
  const placementRequestId = useRef(0);

  const dirty = Boolean(week) && JSON.stringify(form) !== JSON.stringify(initialForm);

  useEffect(() => {
    onGuardChange((confirmation) => {
      if (busy || !dirty) return !busy;
      return window.confirm(confirmation);
    });
    return () => onGuardChange(null);
  }, [busy, dirty, onGuardChange]);

  useEffect(() => {
    function warnBeforeUnload(event) {
      if (!dirty) return;
      event.preventDefault();
      event.returnValue = '';
    }
    window.addEventListener('beforeunload', warnBeforeUnload);
    return () => window.removeEventListener('beforeunload', warnBeforeUnload);
  }, [dirty]);

  function confirmDiscard(confirmation) {
    if (busy) {
      setMessage('Sačekajte da se snimanje završi.');
      return false;
    }
    return !dirty || window.confirm(confirmation);
  }

  useEffect(() => {
    loadPlacements(0);
    return () => { placementRequestId.current += 1; requestId.current += 1; };
  }, []);

  async function loadPlacements(page, nextQuery = query) {
    const currentRequest = ++placementRequestId.current;
    setLoading(true);
    setPlacementError('');
    try {
      const data = await studentPlacements(page, nextQuery);
      if (currentRequest !== placementRequestId.current) return;
      setPlacementPage(data);
      setPlacementPageNumber(page);
    } catch (error) {
      if (currentRequest !== placementRequestId.current) return;
      if (error.status === 401) onSessionExpired();
      else setPlacementError(error.message || 'Realizacije nije moguće učitati.');
    } finally {
      if (currentRequest === placementRequestId.current) setLoading(false);
    }
  }

  async function choose(placement) {
    if (!confirmDiscard('Postoje neposlate izmjene dnevnika. Odbaciti ih?')) return;
    const currentRequest = ++requestId.current;
    setSelected(placement);
    setWeek('');
    setForm({ activities: '', learnings: '', obstacles: '' });
    setInitialForm({ activities: '', learnings: '', obstacles: '' });
    setLogs([]);
    setEvaluations(null);
    setConflictLog(null);
    setConflictRefreshNeeded(false);
    setSavedRefreshNeeded(false);
    setMessage('');
    setLogsLoading(true);
    try {
      const [result, evaluationResult] = await Promise.all([
        weeklyLogs(placement.placementId),
        studentEvaluations(placement.placementId)
      ]);
      if (currentRequest === requestId.current) {
        setLogs(result);
        setEvaluations(evaluationResult);
      }
    } catch (error) {
      if (error.status === 401) {
        onSessionExpired();
      } else if (currentRequest === requestId.current) {
        setMessage(error.message || 'Dnevnik nije moguće učitati.');
      }
    } finally {
      if (currentRequest === requestId.current) {
        setLogsLoading(false);
      }
    }
  }

  function selectWeek(value) {
    if (value !== week && !confirmDiscard('Postoje neposlate izmjene dnevnika. Odbaciti ih?')) return;
    setWeek(value);
    setMessage('');
    setConflictLog(null);
    setConflictRefreshNeeded(false);
    setSavedRefreshNeeded(false);
    const existing = logs.find((log) => log.weekStartDate === value);
    const nextForm = existing
      ? { activities: existing.activities, learnings: existing.learnings || '', obstacles: existing.obstacles || '' }
      : { activities: '', learnings: '', obstacles: '' };
    setForm(nextForm);
    setInitialForm(nextForm);
  }

  async function save(event) {
    event.preventDefault();
    const placementId = selected.placementId;
    const existing = logs.find((log) => log.weekStartDate === week);
    if (conflictLog) {
      setMessage('Izaberite izričitu zamjenu postojećeg zapisa ili promijenite sedmicu.');
      return;
    }
    setBusy(true);
    setMessage('');
    try {
      if (existing) {
        await updateWeeklyLog(existing.weeklyLogId, form);
      } else {
        await createWeeklyLog(placementId, { weekStartDate: week, ...form });
      }
      await refreshSavedLog(placementId);
    } catch (error) {
      if (error.status === 401) {
        onSessionExpired();
      } else if (error.status === 409 && !existing) {
        try {
          const refreshedLogs = await weeklyLogs(placementId);
          setLogs(refreshedLogs);
          setConflictLog(refreshedLogs.find((log) => log.weekStartDate === week) || null);
          setConflictRefreshNeeded(false);
          setMessage('Zapis je u međuvremenu napravljen u drugom prozoru. Vaš tekst je sačuvan iznad.');
        } catch (refreshError) {
          if (refreshError.status === 401) onSessionExpired();
          else { setConflictRefreshNeeded(true); setMessage('Zapis već postoji, ali postojeći zapis nije moguće učitati. Vaš tekst je sačuvan.'); }
        }
      } else {
        setMessage(error.message || 'Zapis nije moguće sačuvati.');
      }
    } finally {
      setBusy(false);
    }
  }

  async function refreshConflict() {
    try {
      const refreshedLogs = await weeklyLogs(selected.placementId);
      setLogs(refreshedLogs);
      setConflictLog(refreshedLogs.find((log) => log.weekStartDate === week) || null);
      setConflictRefreshNeeded(false);
      setMessage('Postojeći zapis je učitan. Vaš tekst ostaje u formi.');
    } catch (error) {
      if (error.status === 401) onSessionExpired();
      else setMessage('Postojeći zapis i dalje nije moguće učitati. Vaš tekst ostaje u formi.');
    }
  }

  async function refreshSavedLog(placementId) {
    try {
      const savedLogs = await weeklyLogs(placementId);
      setLogs(savedLogs);
      const saved = savedLogs.find((log) => log.weekStartDate === week);
      if (saved) {
        const savedForm = { activities: saved.activities, learnings: saved.learnings || '', obstacles: saved.obstacles || '' };
        setForm(savedForm);
        setInitialForm(savedForm);
      }
      setSavedRefreshNeeded(false);
      setMessage('Zapis je sačuvan.');
    } catch (error) {
      if (error.status === 401) onSessionExpired();
      else {
        setSavedRefreshNeeded(true);
        setMessage('Zapis je sačuvan, ali osvježavanje prikaza nije uspjelo. Vaš unos ostaje u formi.');
      }
    }
  }

  async function refreshSaved() {
    setBusy(true);
    setMessage('');
    try {
      await refreshSavedLog(selected.placementId);
    } finally {
      setBusy(false);
    }
  }

  async function replaceConflict() {
    if (!conflictLog || !window.confirm('Zamijeniti postojeći zapis vašim tekstom?')) return;
    setBusy(true);
    setMessage('');
    try {
      await updateWeeklyLog(conflictLog.weeklyLogId, form);
      setConflictLog(null);
      await refreshSavedLog(selected.placementId);
    } catch (error) {
      if (error.status === 401) onSessionExpired();
      else setMessage(error.message || 'Zapis nije moguće izmijeniti. Vaš tekst ostaje u formi.');
    } finally { setBusy(false); }
  }

  const weeks = weeklyRanges(selected?.periodStartDate, selected?.periodEndDate);

  return <section className="card diary-page">
    <h1>Sedmični dnevnik</h1>
    {!selected ? <>
      <p>Izaberite realizovanu praksu za pregled i unos dnevnika.</p>
      <form className="list-search" onSubmit={(event) => {
        event.preventDefault();
        const nextQuery = searchInput.trim();
        setQuery(nextQuery);
        loadPlacements(0, nextQuery);
      }}>
        <label className="field">Pretraga po naslovu ili kompaniji
          <input type="search" maxLength={200} value={searchInput} onChange={(event) => setSearchInput(event.target.value)} />
        </label>
        <button>Pretraži</button>
      </form>
      {loading && <p>Učitavanje realizacija…</p>}
      {!loading && placementPage?.items.length > 0 && <>
      <p className="table-hint">Pomjerite tabelu vodoravno za sve podatke.</p>
      <div className="table-wrap" tabIndex={0} role="region" aria-label="Realizacije praksi"><table><thead><tr><th>Kompanija</th><th>Oglas</th><th>Period</th></tr></thead><tbody>
        {placementPage?.items.map((item) => <tr key={item.placementId}>
          <td><button type="button" className="title-link" onClick={() => choose(item)}>{item.companyName}</button></td>
          <td>{item.internshipTitle}</td><td className="date-range">{formatDate(item.periodStartDate)}<span>– {formatDate(item.periodEndDate)}</span></td>
        </tr>)}
      </tbody></table></div></>}
      {placementError && <div className="error" role="alert"><p>{placementError}</p><button type="button" onClick={() => loadPlacements(placementPageNumber)}>Pokušaj ponovo</button></div>}
      {!loading && !placementError && placementPage?.items.length === 0 && <p className="empty">{query ? 'Nema realizacija za unesenu pretragu.' : 'Još nemate realizovanu praksu.'}</p>}
      {!loading && placementPage && <div className="pages"><button type="button" disabled={placementPageNumber === 0} onClick={() => loadPlacements(placementPageNumber - 1)}>Prethodna</button><span>Stranica {placementPageNumber + 1}</span><button type="button" disabled={(placementPageNumber + 1) * placementPage.size >= placementPage.total} onClick={() => loadPlacements(placementPageNumber + 1)}>Sljedeća</button></div>}
    </> : <>
      <button type="button" className="secondary" disabled={busy} onClick={() => {
        if (confirmDiscard('Postoje neposlate izmjene dnevnika. Odbaciti ih?')) {
          requestId.current += 1;
          setSelected(null);
          setWeek('');
        }
      }}>Promijeni praksu</button>
      <header className="placement-heading">
        <p className="company-name">{selected.companyName}</p>
        <h2>{selected.internshipTitle}</h2>
        <p className="muted">Period prakse: {formatDate(selected.periodStartDate)} – {formatDate(selected.periodEndDate)}</p>
      </header>
      {logsLoading ? <p>Učitavanje dnevnika…</p> : <>
        <div className="weekly-workspace">
          <section className="week-picker" aria-label="Sedmice prakse">
            <h3>Izaberite sedmicu</h3>
            <div className="week-list">
              {weeks.map((item) => {
                const existing = logs.some((log) => log.weekStartDate === item.weekStartDate);
                return <button type="button" key={item.weekStartDate} disabled={busy}
                  className={week === item.weekStartDate ? 'week-current' : 'week-option'}
                  aria-pressed={week === item.weekStartDate}
                  onClick={() => selectWeek(item.weekStartDate)}>
                  <span>{item.range}</span>
                  <small>{item.partial ? `Dio prakse: ${item.practiceRange}` : 'Cijela sedmica prakse'} · {existing ? 'Zapis postoji' : 'Zapis nije unesen'}</small>
                </button>;
              })}
            </div>
          </section>
          <div className="week-editor">
            {!week && <p className="empty">Izaberite sedmicu za pregled ili unos zapisa.</p>}
            {week && <form className="cv-form weekly-log-form" onSubmit={save}>
              <div className="week-editor-heading">
                <h3>Sedmica od {formatDate(week)}</h3>
                <p className={dirty && !savedRefreshNeeded ? 'draft-state' : 'muted'} aria-live="polite">
                  {busy ? 'Čuvanje…' : savedRefreshNeeded ? 'Zapis je sačuvan; prikaz čeka osvježavanje.' : dirty ? 'Imate neposlate izmjene.' : logs.some((log) => log.weekStartDate === week) ? 'Prikazan je sačuvani zapis.' : 'Zapis još nije unesen.'}
                </p>
              </div>
              <fieldset disabled={busy}>
                <label>Aktivnosti (obavezno)
                  <textarea required maxLength="10000" value={form.activities} onChange={(event) => setForm({ ...form, activities: event.target.value })} />
                </label>
                <label>Šta sam naučio/la
                  <textarea maxLength="10000" value={form.learnings} onChange={(event) => setForm({ ...form, learnings: event.target.value })} />
                </label>
                <label>Prepreke
                  <textarea maxLength="10000" value={form.obstacles} onChange={(event) => setForm({ ...form, obstacles: event.target.value })} />
                </label>
                <button>{busy ? 'Čuvanje…' : 'Sačuvaj zapis'}</button>
              </fieldset>
            </form>}
            {conflictLog && <div className="notice">
              <p>Postojeći zapis za ovu sedmicu:</p>
              <dl className="detail-list">
                <dt>Aktivnosti</dt><dd>{conflictLog.activities}</dd>
                <dt>Šta sam naučio/la</dt><dd>{conflictLog.learnings || 'Nije navedeno.'}</dd>
                <dt>Prepreke</dt><dd>{conflictLog.obstacles || 'Nisu navedene.'}</dd>
              </dl>
              <button type="button" disabled={busy} onClick={replaceConflict}>Primijeni moj tekst kao izmjenu</button>
            </div>}
            {conflictRefreshNeeded && <button type="button" disabled={busy} onClick={refreshConflict}>Učitaj postojeći zapis</button>}
            {savedRefreshNeeded && <button type="button" disabled={busy} onClick={refreshSaved}>Osvježi prikaz zapisa</button>}
          </div>
        </div>
        <h3>Sačuvani zapisi</h3>
        {logs.length === 0 ? <p className="empty">Za ovu realizaciju nema unesenih zapisa.</p> : <ul className="saved-log-list">
          {logs.map((log) => <li key={log.weeklyLogId}>
            <button type="button" className="title-link" disabled={busy} onClick={() => selectWeek(log.weekStartDate)}>Sedmica od {formatDate(log.weekStartDate)}</button><p className="preserve">{log.activities}</p>
          </li>)}
        </ul>}
        {evaluations && <EvaluationReview evaluations={evaluations} />}
      </>}
    </>}
    {message && <p className={message === 'Zapis je sačuvan.' ? 'notice' : 'error'} role="alert">{message}</p>}
  </section>;
}

// Ovdje na jednom mjestu prikazujem kompanijsku i fakultetsku procjenu.
function EvaluationReview({ evaluations }) {
  return <section className="evaluation-review">
    <h3>Završni pregled prakse</h3>
    <dl className="detail-list">
      <dt>Student</dt><dd>{evaluations.studentName}</dd>
      <dt>Kompanija</dt><dd>{evaluations.companyName}</dd>
      <dt>Oglas</dt><dd>{evaluations.internshipTitle}</dd>
      <dt>Period</dt><dd>{formatDate(evaluations.periodStartDate)} – {formatDate(evaluations.periodEndDate)}</dd>
    </dl>
    <div className="evaluation-grid">
      <EvaluationCard title="Procjena kompanije" scale="skala 1–5" evaluation={evaluations.companyEvaluation} />
      <EvaluationCard title="Ocjena fakulteta" scale="skala 5–10" evaluation={evaluations.facultyEvaluation} />
    </div>
  </section>;
}

function EvaluationCard({ title, scale, evaluation }) {
  return <article className="evaluation-card">
    <h4>{title} <small>{scale}</small></h4>
    {!evaluation ? <p className="muted">Procjena još nije unesena.</p> : <>
      <p><strong>Ocjena:</strong> {evaluation.grade}</p>
      <p className="preserve"><strong>Komentar:</strong><br />{evaluation.comment || 'Nije naveden.'}</p>
      <p className="muted">Posljednja izmjena: {formatEvaluationTime(evaluation.updatedAt)}</p>
    </>}
  </article>;
}

function formatEvaluationTime(value) {
  if (!value) return '';
  const zonedValue = /(?:Z|[+-]\d\d:\d\d)$/.test(value) ? value : `${value}Z`;
  return new Intl.DateTimeFormat('sr-Latn-BA', {
    dateStyle: 'medium',
    timeStyle: 'short'
  }).format(new Date(zonedValue));
}

// Ovdje iz perioda prakse računam koje sedmice student može vidjeti u dnevniku.
function weeklyRanges(periodStartDate, periodEndDate) {
  if (!periodStartDate || !periodEndDate) {
    return [];
  }
  const start = new Date(`${periodStartDate}T00:00:00Z`);
  const end = new Date(`${periodEndDate}T00:00:00Z`);
  const monday = new Date(start);
  monday.setUTCDate(start.getUTCDate() - ((start.getUTCDay() + 6) % 7));
  const values = [];
  while (monday <= end) {
    const weekStartDate = monday.toISOString().slice(0, 10);
    const sunday = new Date(monday);
    sunday.setUTCDate(sunday.getUTCDate() + 6);
    const weekEndDate = sunday.toISOString().slice(0, 10);
    const practiceStartDate = weekStartDate > periodStartDate ? weekStartDate : periodStartDate;
    const practiceEndDate = weekEndDate < periodEndDate ? weekEndDate : periodEndDate;
    values.push({
      weekStartDate,
      range: `${formatDate(weekStartDate)} – ${formatDate(weekEndDate)}`,
      practiceRange: `${formatDate(practiceStartDate)} – ${formatDate(practiceEndDate)}`,
      partial: practiceStartDate !== weekStartDate || practiceEndDate !== weekEndDate
    });
    monday.setUTCDate(monday.getUTCDate() + 7);
  }
  return values;
}

// Ovdje su navigacija prijavljenog studenta, oglasi i zaštita neposlatog unosa pri odlasku sa ekrana.
function StudentArea({ user, onLogout, onSessionExpired, onUserRefreshed, busy, logoutError }) {
  const [view, setView] = useState('internships');
  const [, setCvDirty] = useState(false);
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [draftFilters, setDraftFilters] = useState(emptyFilters);
  const [appliedFilters, setAppliedFilters] = useState(emptyFilters);
  const [options, setOptions] = useState({ companies: [], technologies: [] });
  const [optionsError, setOptionsError] = useState('');
  const [optionsLoading, setOptionsLoading] = useState(true);
  const [selectedInternshipId, setSelectedInternshipId] = useState(null);
  const [detail, setDetail] = useState(null);
  const [detailError, setDetailError] = useState('');
  const [detailLoading, setDetailLoading] = useState(false);
  const [applying, setApplying] = useState(false);
  const [applicationMessage, setApplicationMessage] = useState(null);
  const listRequest = useRef(0);
  const optionRequest = useRef(0);
  const detailRequest = useRef(0);
  const cvGuard = useRef(null);
  const weeklyLogGuard = useRef(null);

  async function load(targetPage, filters) {
    const requestId = ++listRequest.current;
    setLoading(true);
    setError('');
    try {
      const result = await internships(targetPage, filters);
      if (requestId !== listRequest.current) {
        return;
      }
      setData(result);
      setPage(targetPage);
    } catch (loadError) {
      if (requestId !== listRequest.current) {
        return;
      }
      if (loadError.status === 401) {
        onSessionExpired();
        return;
      }
      setError('Oglase trenutno nije moguće učitati. Pokušajte ponovo.');
    } finally {
      if (requestId === listRequest.current) {
        setLoading(false);
      }
    }
  }

  async function loadOptions() {
    const requestId = ++optionRequest.current;
    setOptionsLoading(true);
    setOptionsError('');
    try {
      const result = await filterOptions();
      if (requestId === optionRequest.current) {
        setOptions(result);
      }
    } catch (loadError) {
      if (requestId !== optionRequest.current) {
        return;
      }
      if (loadError.status === 401) {
        onSessionExpired();
        return;
      }
      setOptionsError('Opcije filtera trenutno nisu dostupne. Pokušajte ponovo.');
    } finally {
      if (requestId === optionRequest.current) {
        setOptionsLoading(false);
      }
    }
  }

  useEffect(() => {
    load(0, emptyFilters);
    loadOptions();
    return () => {
      listRequest.current += 1;
      optionRequest.current += 1;
      detailRequest.current += 1;
    };
  }, []);

  function applyFilters(event) {
    event.preventDefault();
    const filters = { ...draftFilters, query: draftFilters.query.trim() };
    setDraftFilters(filters);
    setAppliedFilters(filters);
    load(0, filters);
  }

  function clearFilters() {
    setDraftFilters(emptyFilters);
    setAppliedFilters(emptyFilters);
    load(0, emptyFilters);
  }

  async function openDetail(internshipId) {
    const requestId = ++detailRequest.current;
    setSelectedInternshipId(internshipId);
    setDetail(null);
    setDetailError('');
    setApplicationMessage(null);
    setDetailLoading(true);
    try {
      const result = await internship(internshipId);
      if (requestId === detailRequest.current) {
        setDetail(result);
      }
    } catch (loadError) {
      if (requestId !== detailRequest.current) {
        return;
      }
      if (loadError.status === 401) {
        onSessionExpired();
        return;
      }
      setDetailError(loadError.status === 404
        ? 'Oglas više nije dostupan.'
        : 'Detalj oglasa trenutno nije moguće učitati. Pokušajte ponovo.');
    } finally {
      if (requestId === detailRequest.current) {
        setDetailLoading(false);
      }
    }
  }

  function backToList() {
    detailRequest.current += 1;
    setSelectedInternshipId(null);
    setDetail(null);
    setDetailError('');
    setApplicationMessage(null);
  }

  async function apply(detailToApply) {
    if (!window.confirm(`Poslati prijavu za oglas „${detailToApply.title}“ kompanije ${detailToApply.companyName}?`)) {
      return;
    }
    setApplying(true);
    setApplicationMessage(null);
    try {
      await applyForInternship(detailToApply.internshipId);
      setApplicationMessage({ text: 'Prijava je uspješno poslana.', applied: true });
    } catch (applyError) {
      if (applyError.status === 401) {
        onSessionExpired();
        return;
      }
      if (applyError.status === 409) {
        setApplicationMessage({ text: 'Već ste prijavljeni na ovaj oglas.', applied: true });
      } else if (applyError.status === 404) {
        setApplicationMessage({ text: 'Oglas više nije dostupan za prijavu.', error: true });
      } else {
        setApplicationMessage({ text: 'Prijavu trenutno nije moguće poslati. Pokušajte ponovo.', error: true });
      }
    } finally {
      setApplying(false);
    }
  }

  function changeView(nextView) {
    if (view === 'cv' && nextView !== 'cv' && cvGuard.current
        && !cvGuard.current('Postoje neposlate izmjene CV-a. Odbaciti ih?')) {
      return;
    }
    if (view === 'weekly-log' && nextView !== 'weekly-log' && weeklyLogGuard.current
        && !weeklyLogGuard.current('Postoje neposlate izmjene dnevnika. Odbaciti ih?')) {
      return;
    }
    setView(nextView);
  }

  async function requestLogout() {
    if (view === 'cv' && cvGuard.current
        && !cvGuard.current('Postoje neposlate izmjene CV-a. Odbaciti ih i odjaviti se?')) {
      return;
    }
    if (view === 'weekly-log' && weeklyLogGuard.current
        && !weeklyLogGuard.current('Postoje neposlate izmjene dnevnika. Odbaciti ih i odjaviti se?')) {
      return;
    }
    await onLogout();
  }

  return (
    <>
      <header className="top"><div className="shell top-inner">
        <div className="portal-identity"><span className="brand">Studentske prakse</span><span className="role-label">Student</span></div>
        <div className="account-menu">
          <span className="account-name">{user.displayName}</span>
          <button className="logout-button" type="button" onClick={requestLogout} disabled={busy}>{busy ? 'Odjava u toku…' : 'Odjava'}</button>
        </div>
        <nav className="student-nav" aria-label="Navigacija studenta">
          <button type="button" aria-current={view === 'internships' ? 'page' : undefined} className={view === 'internships' ? 'nav-current' : 'nav-link'} onClick={() => changeView('internships')}>Oglasi</button>
          <button type="button" aria-current={view === 'recommendations' ? 'page' : undefined} className={view === 'recommendations' ? 'nav-current' : 'nav-link'} onClick={() => changeView('recommendations')}>Preporuke</button>
          <button type="button" aria-current={view === 'applications' ? 'page' : undefined} className={view === 'applications' ? 'nav-current' : 'nav-link'} onClick={() => changeView('applications')}>Moje prijave</button>
          <button type="button" aria-current={view === 'weekly-log' ? 'page' : undefined} className={view === 'weekly-log' ? 'nav-current' : 'nav-link'} onClick={() => changeView('weekly-log')}>Dnevnik</button>
          <button type="button" aria-current={view === 'cv' ? 'page' : undefined} className={view === 'cv' ? 'nav-current' : 'nav-link'} onClick={() => changeView('cv')}>Moj CV</button>
        </nav>
      </div></header>
      <main className="shell">
        {logoutError && <p className="error" role="alert">{logoutError}</p>}
        {view === 'recommendations' ? <RecommendationsPage onSessionExpired={onSessionExpired} onOpen={(id) => { setView('internships'); openDetail(id); }} /> : view === 'cv' ? <CvPage
          onDirtyChange={setCvDirty}
          onGuardChange={(guard) => { cvGuard.current = guard; }}
          onSessionExpired={onSessionExpired}
          onProfileSaved={onUserRefreshed}
        /> : view === 'applications' ? <ApplicationsPage onSessionExpired={onSessionExpired} /> : view === 'weekly-log' ? <WeeklyLogPage
          onSessionExpired={onSessionExpired}
          onGuardChange={(guard) => { weeklyLogGuard.current = guard; }}
        /> : <section className="card">
          {!selectedInternshipId && <h1>Dostupni oglasi za praksu</h1>}
          {selectedInternshipId ? (
            <InternshipDetail detail={detail} loading={detailLoading} error={detailError}
              onBack={backToList} onRetry={() => openDetail(selectedInternshipId)} onApply={apply}
              applying={applying} applicationMessage={applicationMessage} />
          ) : <>
            <FilterForm draft={draftFilters} options={options} loading={optionsLoading}
              onChange={setDraftFilters} onSubmit={applyFilters} onClear={clearFilters} />
            {optionsError && <div className="error" role="alert"><p>{optionsError}</p><button type="button" onClick={loadOptions}>Pokušaj ponovo</button></div>}
            {loading && <p aria-live="polite">Učitavanje oglasa…</p>}
            {error && <div className="error" role="alert"><p>{error}</p><button type="button" onClick={() => load(page, appliedFilters)}>Pokušaj ponovo</button></div>}
            {!loading && !error && data && <InternshipList data={data} page={page}
              filtersApplied={appliedFilters} onPageChange={load} onOpenDetail={openDetail} />}
          </>}
        </section>}
      </main>
    </>
  );
}

// Ovdje obnavljam sesiju i odlučujem da li se vidi prijava ili studentski dio.
export default function App() {
  const [user, setUser] = useState(null);
  const [loadingSession, setLoadingSession] = useState(true);
  const [sessionError, setSessionError] = useState('');
  const [logoutError, setLogoutError] = useState('');
  const [busy, setBusy] = useState(false);
  const [sessionKey, setSessionKey] = useState(0);
  const sessionVersion = useRef(0);
  const restoreRequest = useRef(0);

  useEffect(() => {
    restoreSession();
  }, []);

  async function restoreSession() {
    const requestId = ++restoreRequest.current;
    setLoadingSession(true);
    setSessionError('');
    try {
      const activeUser = await currentUser();
      if (requestId !== restoreRequest.current) {
        return;
      }
      if (activeUser.role !== 'STUDENT') {
        try {
          await logout();
        } catch {
        }
        setSessionError('Ovaj portal je dostupan samo studentima.');
      } else {
        activateUser(activeUser);
        setLogoutError('');
      }
    } catch (error) {
      if (requestId === restoreRequest.current && error.status !== 401) {
        setSessionError('Backend trenutno nije dostupan. Pokušajte ponovo.');
      }
    } finally {
      if (requestId === restoreRequest.current) setLoadingSession(false);
    }
  }

  function activateUser(activeUser) {
    const nextSession = ++sessionVersion.current;
    setSessionKey(nextSession);
    setUser(activeUser);
  }

  function expireSession(expectedSession) {
    if (expectedSession !== sessionVersion.current) return;
    ++sessionVersion.current;
    setSessionKey(sessionVersion.current);
    setUser(null);
    setSessionError('Sesija je istekla. Prijavite se ponovo.');
  }

  async function handleLogin(username, password) {
    setBusy(true);
    setSessionError('');
    try {
      const result = await login(username, password);
      if (result.user.role !== 'STUDENT') {
        try {
          await logout();
        } catch {
        }
        const roleError = new Error();
        roleError.userMessage = 'Ovaj portal je dostupan samo studentima.';
        throw roleError;
      }
      ++restoreRequest.current;
      activateUser(result.user);
    } finally {
      setBusy(false);
    }
  }

  async function handleLogout() {
    setBusy(true);
    setLogoutError('');
    try {
      await logout();
      ++sessionVersion.current;
      setSessionKey(sessionVersion.current);
      setUser(null);
    } catch (error) {
      setLogoutError('Odjava nije potvrđena. Pokušajte ponovo.');
    } finally {
      setBusy(false);
    }
  }

  if (loadingSession) {
    return <main className="shell"><p>Provjera sesije…</p></main>;
  }
  if (!user) {
    return <><LoginForm onLogin={handleLogin} busy={busy} />{sessionError && <p className="session-error" role="alert">{sessionError} <button type="button" onClick={restoreSession}>Pokušaj ponovo</button></p>}</>;
  }
  return <StudentArea
    user={user}
    sessionKey={sessionKey}
    onLogout={handleLogout}
    onSessionExpired={() => expireSession(sessionKey)}
    onUserRefreshed={async () => {
      const refreshedUser = await currentUser();
      if (sessionKey === sessionVersion.current) setUser(refreshedUser);
    }}
    busy={busy}
    logoutError={logoutError}
  />;
}
