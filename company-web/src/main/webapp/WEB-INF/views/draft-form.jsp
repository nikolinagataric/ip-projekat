<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="sr-Latn">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>${edit ? 'Uredi nacrt' : 'Nova praksa'}</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/site.css">
</head>
<body>
<c:set var="navSection" value="internships" scope="request"/>
<%@ include file="header.jspf" %>
<main class="shell workspace"><section class="card">
  <h1>${edit ? 'Uredi nacrt oglasa' : 'Nova praksa'}</h1>
  <p>Nacrt još nije objavljen i vidljiv je samo vašoj kompaniji.</p>
  <c:if test="${not empty error}"><p class="error"><c:out value="${error}"/></p></c:if>
  <form method="post" class="draft-form" id="draft-form">
    <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
    <c:if test="${edit}"><input type="hidden" name="id" value="${internshipId}"></c:if>
    <input type="hidden" name="page" value="${page}">
    <fieldset class="form-section"><legend>Osnovni podaci</legend>
    <label class="field">Naslov
      <input name="title" maxlength="200" required value="<c:out value='${form.title}'/>">
    </label>
    <label class="field">Opis
      <textarea name="description" maxlength="10000" required><c:out value="${form.description}"/></textarea>
    </label>
    </fieldset>
    <fieldset class="form-section"><legend>Uslovi prakse</legend>
    <div class="form-columns">
    <label class="field">Zahtjevi
      <textarea name="requirements" maxlength="10000"><c:out value="${form.requirements}"/></textarea>
    </label>
    <label class="field">Ograničenja
      <textarea name="restrictions" maxlength="10000"><c:out value="${form.restrictions}"/></textarea>
    </label>
    </div></fieldset>
    <fieldset class="form-section"><legend>Period i prijavljivanje</legend>
    <div class="form-columns date-fields">
      <label class="field">Početak prakse
        <input type="date" name="periodStartDate" required value="<c:out value='${form.periodStartDate}'/>">
      </label>
      <label class="field">Kraj prakse
        <input type="date" name="periodEndDate" required value="<c:out value='${form.periodEndDate}'/>">
      </label>
      <label class="field">Rok prijave
        <input type="date" name="applicationDeadline" required value="<c:out value='${form.applicationDeadline}'/>">
      </label>
    </div>
    </fieldset>
    <fieldset class="form-section">
      <legend>Tehnologije</legend>
      <p class="hint">Izaberite najmanje jednu tehnologiju.</p>
      <div class="technologies"><c:forEach items="${technologies}" var="technology">
        <c:set var="selected" value="false"/>
        <c:forEach items="${form.technologyIds}" var="selectedId"><c:if test="${selectedId == technology.technologyId}"><c:set var="selected" value="true"/></c:if></c:forEach>
        <label><input type="checkbox" name="technologyIds" value="${technology.technologyId}" ${selected ? 'checked' : ''}> <c:out value="${technology.name}"/></label>
      </c:forEach></div>
    </fieldset>
    <button>${edit ? 'Sačuvaj nacrt' : 'Kreiraj nacrt'}</button>
  </form>
  <c:url var="back" value="/internships"><c:param name="page" value="${page}"/></c:url>
  <p><a href="<c:out value='${back}'/>">Nazad na moje oglase</a></p>
</section></main>
<script>
  const form = document.getElementById('draft-form');
  const start = form.elements.periodStartDate;
  const end = form.elements.periodEndDate;
  const deadline = form.elements.applicationDeadline;
  const technologyInputs = [...form.querySelectorAll('input[name="technologyIds"]')];

  function validateDates() {
    end.setCustomValidity(end.value && start.value && end.value < start.value
      ? 'Kraj perioda ne može biti prije početka prakse.'
      : '');
    deadline.setCustomValidity(deadline.value && start.value && deadline.value > start.value
      ? 'Rok prijave ne može biti nakon početka prakse.'
      : '');
  }

  function validateTechnologies() {
    technologyInputs[0].setCustomValidity(technologyInputs.some(input => input.checked)
      ? ''
      : 'Izaberite najmanje jednu tehnologiju.');
  }

  [start, end, deadline].forEach(input => {
    input.addEventListener('input', validateDates);
    input.addEventListener('change', validateDates);
  });
  technologyInputs.forEach(input => input.addEventListener('change', validateTechnologies));
  form.addEventListener('submit', event => {
    validateDates();
    validateTechnologies();
    if (!form.checkValidity()) {
      event.preventDefault();
      form.reportValidity();
    }
  });
</script>
</body>
</html>
