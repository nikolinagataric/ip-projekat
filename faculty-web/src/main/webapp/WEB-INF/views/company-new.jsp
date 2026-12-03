<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="sr-Latn">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Nova kompanija</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/site.css">
</head>
<body>
<c:set var="navSection" value="companies" scope="request"/>
<%@ include file="header.jspf" %>
<main class="shell workspace">
  <section class="card">
    <h1>Nova kompanija</h1>
    <c:if test="${not empty error}">
      <p class="error"><c:out value="${error}"/></p>
    </c:if>
    <form method="post" class="account-form" id="company-form">
      <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
      <label>
        Naziv kompanije
        <input name="companyName" required maxlength="200" value="<c:out value='${companyName}'/>">
      </label>
      <label>
        Korisničko ime
        <input name="username" required maxlength="100" value="<c:out value='${username}'/>">
      </label>
      <label>
        Lozinka
        <input id="password" type="password" name="password" required minlength="8" maxlength="72">
      </label>
      <label class="checkbox-label">
        <input type="checkbox" name="active" value="true" ${active ? 'checked' : ''}>
        Aktivna
      </label>
      <button>Kreiraj kompaniju</button>
    </form>
    <p><a href="${pageContext.request.contextPath}/companies">Nazad</a></p>
  </section>
</main>
<script>
  const password = document.getElementById('password');
  password.addEventListener('input', () => password.setCustomValidity(''));
  document.getElementById('company-form').addEventListener('submit', event => {
    if (new TextEncoder().encode(password.value).length > 72) {
      event.preventDefault();
      password.setCustomValidity('Lozinka može imati najviše 72 UTF-8 bajta.');
      password.reportValidity();
    }
  });
</script>
</body>
</html>
