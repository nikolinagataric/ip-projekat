<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="sr-Latn">
<head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Promjena lozinke</title><link rel="stylesheet" href="${pageContext.request.contextPath}/assets/site.css"></head>
<body>
<c:set var="navSection" value="password" scope="request"/>
<%@ include file="header.jspf" %>
<main class="shell workspace"><section class="card">
  <h1>Promjena lozinke</h1>
  <p class="form-note">Promjenom lozinke završavaju se sve postojeće prijave ovog naloga. Prijavite se ponovo novom lozinkom.</p>
  <c:if test="${not empty error}"><p class="error"><c:out value="${error}"/></p></c:if>
  <form method="post" class="account-form" id="password-form">
    <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
    <label>Trenutna lozinka<input type="password" name="currentPassword" required autocomplete="current-password"></label>
    <label>Nova lozinka<input type="password" name="newPassword" required minlength="8" autocomplete="new-password"></label>
    <label>Potvrda nove lozinke<input type="password" name="confirmation" required minlength="8" autocomplete="new-password"></label>
    <button type="submit">Promijeni lozinku</button>
  </form>
  <p><a href="${pageContext.request.contextPath}/internships">Nazad na oglase</a></p>
</section></main>
<script>document.getElementById('password-form').addEventListener('submit', event => { const button = event.currentTarget.querySelector('button'); if (button.disabled) event.preventDefault(); else button.disabled = true; });</script>
</body></html>
