<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="sr-Latn">
<head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>${editing ? 'Izmjena studenta' : 'Novi student'}</title><link rel="stylesheet" href="${pageContext.request.contextPath}/assets/site.css"></head>
<body>
<c:set var="navSection" value="students" scope="request"/>
<%@ include file="header.jspf" %>
<main class="shell workspace"><section class="card">
  <h1>${editing ? 'Izmjena podataka studenta' : 'Novi student'}</h1>
  <c:if test="${not empty error}"><p class="error"><c:out value="${error}"/></p></c:if>
  <form method="post" id="student-form" class="student-form">
    <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
    <c:if test="${editing}"><input type="hidden" name="studentId" value="${studentId}"></c:if>
    <c:if test="${not editing}">
      <fieldset class="form-section"><legend>Nalog</legend><div class="form-columns">
      <label class="field">Korisničko ime<input name="username" required maxlength="100" value="<c:out value='${username}'/>"></label>
      <label class="field">Početna lozinka<input id="password" type="password" name="password" required minlength="8" maxlength="72" autocomplete="new-password"><small>Lozinka se poslije greške ne vraća u formu.</small></label>
      </div></fieldset>
    </c:if>
    <c:if test="${editing}"><p>Korisničko ime: <strong><c:out value="${username}"/></strong></p></c:if>
    <fieldset class="form-section"><legend>Studentski podaci</legend><div class="form-columns">
    <label class="field">Broj indeksa<input name="indexNumber" required maxlength="30" value="<c:out value='${indexNumber}'/>"></label>
    <label class="field">Ime<input name="firstName" required maxlength="100" value="<c:out value='${firstName}'/>"></label>
    <label class="field">Prezime<input name="lastName" required maxlength="100" value="<c:out value='${lastName}'/>"></label>
    <label class="field">Email<input type="email" name="email" required maxlength="254" value="<c:out value='${email}'/>"></label>
    </div></fieldset>
    <fieldset class="form-section"><legend>Kontakt i lični podaci</legend><div class="form-columns">
    <label class="field">Telefon<input name="phoneNumber" maxlength="50" value="<c:out value='${phoneNumber}'/>"></label>
    <label class="field">Adresa<input name="address" maxlength="300" value="<c:out value='${address}'/>"></label>
    <label class="field">Datum rođenja<input type="date" name="dateOfBirth" value="<c:out value='${dateOfBirth}'/>"></label>
    </div></fieldset>
    <c:if test="${not editing}"><label class="checkbox-label"><input type="checkbox" name="active" value="true" ${active ? 'checked' : ''}> Aktivan nalog</label></c:if>
    <div class="form-actions"><button type="submit">${editing ? 'Sačuvaj podatke' : 'Kreiraj studenta'}</button> <a href="${pageContext.request.contextPath}/students">Odustani</a></div>
  </form>
</section></main>
<script>
  const form = document.getElementById('student-form');
  let dirty = false;
  let submitting = false;
  form.addEventListener('input', () => dirty = true);
  form.addEventListener('submit', event => {
    if (submitting) { event.preventDefault(); return; }
    const password = document.getElementById('password');
    if (password && new TextEncoder().encode(password.value).length > 72) {
      event.preventDefault(); password.setCustomValidity('Lozinka može imati najviše 72 UTF-8 bajta.'); password.reportValidity(); return;
    }
    submitting = true; dirty = false; form.querySelector('button[type=submit]').disabled = true;
  });
  window.addEventListener('beforeunload', event => { if (dirty && !submitting) { event.preventDefault(); event.returnValue = ''; } });
</script>
</body></html>
