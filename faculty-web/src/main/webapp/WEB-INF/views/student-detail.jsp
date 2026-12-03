<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="sr-Latn">
<head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Student <c:out value="${student.indexNumber}"/></title><link rel="stylesheet" href="${pageContext.request.contextPath}/assets/site.css"></head>
<body>
<c:set var="navSection" value="students" scope="request"/>
<%@ include file="header.jspf" %>
<main class="shell workspace"><section class="card">
  <p><a href="${pageContext.request.contextPath}/students">← Lista studenata</a></p>
  <c:if test="${not empty notice}"><p class="notice"><c:out value="${notice}"/></p></c:if>
  <c:if test="${not empty error}"><p class="error"><c:out value="${error}"/></p></c:if>
  <h1><c:out value="${student.firstName} ${student.lastName}"/></h1>
  <p class="student-index">Indeks: <strong><c:out value="${student.indexNumber}"/></strong></p>
  <dl class="details">
    <dt>Korisničko ime</dt><dd><c:out value="${student.username}"/></dd>
    <dt>Email</dt><dd><c:out value="${student.email}"/></dd>
    <dt>Telefon</dt><dd><c:out value="${empty student.phoneNumber ? 'Nije uneseno' : student.phoneNumber}"/></dd>
    <dt>Adresa</dt><dd><c:out value="${empty student.address ? 'Nije uneseno' : student.address}"/></dd>
    <dt>Datum rođenja</dt><dd><c:out value="${empty student.dateOfBirth ? 'Nije uneseno' : student.dateOfBirth}"/></dd>
    <dt>Status naloga</dt><dd>${student.active ? 'Aktivan' : 'Neaktivan'}</dd>
  </dl>
  <div class="student-actions">
    <a class="button" href="${pageContext.request.contextPath}/students/form?id=${student.studentId}">Izmijeni podatke</a>
    <form method="post" onsubmit="return confirm('${student.active ? 'Deaktivirati studentski nalog?' : 'Aktivirati studentski nalog?'}');">
      <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${student.studentId}"><input type="hidden" name="action" value="${student.active ? 'deactivate' : 'activate'}"><button class="secondary">${student.active ? 'Deaktiviraj' : 'Aktiviraj'}</button>
    </form>
    <form method="post" onsubmit="return confirm('Trajno obrisati studenta bez prijava? Ova radnja se ne može poništiti.');">
      <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${student.studentId}"><input type="hidden" name="action" value="delete"><button class="danger">Obriši studenta</button>
    </form>
  </div>
  <p class="hint">Brisanje i deaktivacija su odvojene radnje. Student koji ima prijave ne može biti fizički obrisan.</p>
</section></main>
</body></html>
