<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="sr-Latn">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Prijava — Fakultet | Studentske prakse</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/site.css">
</head>
<body class="login-page">
<main class="shell login-shell">
  <section class="login-panel" aria-labelledby="login-title">
    <p class="eyebrow">Studentske prakse / Fakultet</p>
    <h1 id="login-title">Prijava</h1>
    <div class="login-messages" aria-live="polite">
      <c:if test="${not empty notice}"><p class="notice"><c:out value="${notice}"/></p></c:if>
      <c:if test="${not empty error}"><p class="error" role="alert"><c:out value="${error}"/></p></c:if>
    </div>
    <form method="post" class="login-form" id="login-form">
      <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
      <label for="username">Korisničko ime</label>
      <input id="username" name="username" autocomplete="username" maxlength="100" required value="<c:out value='${username}'/>">
      <label for="password">Lozinka</label>
      <input id="password" type="password" name="password" autocomplete="current-password" maxlength="72" required>
      <button type="submit">Prijava</button>
      <c:if test="${applicationScope.demoLoginEnabled and (pageContext.request.serverName eq 'localhost' or pageContext.request.serverName eq '127.0.0.1')
          and (pageContext.request.remoteAddr eq '127.0.0.1' or pageContext.request.remoteAddr eq '0:0:0:0:0:0:0:1' or pageContext.request.remoteAddr eq '::1')}">
        <button type="button" id="demo-fill" class="demo-fill" data-username="milena.radovic" data-password="Fakultet!2026">
          Popuni podatke za odbranu
        </button>
      </c:if>
    </form>
  </section>
</main>
<script>
  const form = document.getElementById('login-form');
  const demoFill = document.getElementById('demo-fill');
  demoFill?.addEventListener('click', () => {
    form.elements.username.value = demoFill.dataset.username;
    form.elements.password.value = demoFill.dataset.password;
  });
  form.addEventListener('submit', event => {
    const button = form.querySelector('button[type="submit"]');
    if (button.disabled) { event.preventDefault(); return; }
    button.disabled = true;
    if (demoFill) demoFill.disabled = true;
    button.textContent = 'Prijava u toku…';
    event.currentTarget.setAttribute('aria-busy', 'true');
  });
</script>
</body>
</html>
