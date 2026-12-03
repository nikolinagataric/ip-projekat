<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="sr-Latn">
<head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>CSV uvoz studenata</title><link rel="stylesheet" href="${pageContext.request.contextPath}/assets/site.css"></head>
<body>
<c:set var="navSection" value="students" scope="request"/>
<%@ include file="header.jspf" %>
<main class="shell workspace"><section class="card">
  <p><a href="${pageContext.request.contextPath}/students">← Lista studenata</a></p>
  <h1>CSV uvoz studenata</h1>
  <c:if test="${not empty notice}"><p class="notice"><c:out value="${notice}"/></p></c:if>
  <c:if test="${not empty error}"><p class="error preserve"><c:out value="${error}"/></p></c:if>
  <div class="csv-layout"><div>
  <p>Datoteka mora biti UTF-8 CSV, veličine najviše 1 MiB i sa najviše 1.000 studenata. Podržani su BOM, navodnici i zarezi unutar navodnika.</p>
  <p>Obavezno zaglavlje:</p><pre class="csv-header">username,<wbr>password,<wbr>indexNumber,<wbr>firstName,<wbr>lastName,<wbr>email</pre>
  <p>Ako je bilo koji red neispravan, cijeli uvoz se poništava. Postojeći studenti se ne mijenjaju niti preskaču.</p>
  </div><div class="csv-upload">
  <form method="post" enctype="multipart/form-data" id="import-form" class="account-form">
    <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
    <label>CSV datoteka<input type="file" name="file" accept=".csv,text/csv" required></label>
    <button type="submit">Uvezi studente</button>
  </form>
  <p><a href="${pageContext.request.contextPath}/assets/studenti-primjer.csv" download>Preuzmi primjer CSV-a</a></p>
</div></div>
</section></main>
<script>document.getElementById('import-form').addEventListener('submit', event => { const button = event.currentTarget.querySelector('button'); if (button.disabled) { event.preventDefault(); } else { button.disabled = true; } });</script>
</body></html>
