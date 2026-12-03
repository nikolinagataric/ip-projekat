<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="sr-Latn">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Studenti</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/site.css">
</head>
<body>
<c:set var="navSection" value="students" scope="request"/>
<%@ include file="header.jspf" %>
<main class="shell workspace">
  <c:if test="${not empty notice}"><p class="notice"><c:out value="${notice}"/></p></c:if>
  <section class="card">
    <h1>Studenti</h1>
    <form method="get" class="row">
      <label class="field">Aktivnost
        <select name="active">
          <option value="">Svi studenti</option>
          <option value="true" ${active == 'true' ? 'selected' : ''}>Aktivni</option>
          <option value="false" ${active == 'false' ? 'selected' : ''}>Neaktivni</option>
        </select>
      </label>
      <button>Primijeni filter</button>
      <a class="button" href="${pageContext.request.contextPath}/students/form">Novi student</a>
      <a class="button secondary" href="${pageContext.request.contextPath}/students/import">CSV uvoz</a>
    </form>
    <p class="total">Ukupno: <c:out value="${data.total}"/></p>
    <p class="table-hint">Pomjerite tabelu vodoravno za sve podatke.</p>
  <div class="table-wrap" tabindex="0" role="region" aria-label="Pregled podataka">
      <table class="wide-table students-table">
        <thead><tr><th>Indeks</th><th>Student</th><th>Korisničko ime</th><th>Email</th><th>Status</th><th></th></tr></thead>
        <tbody>
        <c:forEach items="${data.items}" var="student">
          <tr>
            <td><strong><c:out value="${student.indexNumber}"/></strong></td>
            <td><c:out value="${student.firstName} ${student.lastName}"/></td>
            <td><c:out value="${student.username}"/></td>
            <td><c:out value="${student.email}"/></td>
            <td><span class="badge ${student.active ? '' : 'off'}">${student.active ? 'Aktivan' : 'Neaktivan'}</span></td>
            <td><a href="${pageContext.request.contextPath}/students/view?id=${student.studentId}">Detalji</a></td>
          </tr>
        </c:forEach>
        </tbody>
      </table>
    </div>
    <c:if test="${empty data.items}"><p class="empty">Nema studenata za prikaz.</p></c:if>
    <div class="pages"><span>Stranica <c:out value="${data.page + 1}"/></span>
      <c:if test="${data.page gt 0}">
        <c:url var="previous" value="/students"><c:param name="active" value="${active}"/><c:param name="page" value="${data.page - 1}"/></c:url>
        <a href="<c:out value='${previous}'/>">Prethodna</a>
      </c:if>
      <c:if test="${(data.page + 1) * data.size lt data.total}">
        <c:url var="next" value="/students"><c:param name="active" value="${active}"/><c:param name="page" value="${data.page + 1}"/></c:url>
        <a href="<c:out value='${next}'/>">Sljedeća</a>
      </c:if>
    </div>
  </section>
</main>
</body>
</html>
