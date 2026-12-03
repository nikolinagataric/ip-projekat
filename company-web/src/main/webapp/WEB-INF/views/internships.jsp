<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="sr-Latn">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Moji oglasi</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/site.css">
</head>
<body>
<c:set var="navSection" value="internships" scope="request"/>
<%@ include file="header.jspf" %>
<main class="shell workspace"><section class="card">
  <div class="page-heading"><h1>Moji oglasi</h1><a class="button" href="${pageContext.request.contextPath}/internships/new">Nova praksa</a></div>
  <c:if test="${not empty notice}"><p class="notice"><c:out value="${notice}"/></p></c:if>
  <c:if test="${not empty actionError}"><p class="error"><c:out value="${actionError}"/></p></c:if>

  <p class="total">Ukupno: <c:out value="${data.total}"/></p>
  <p class="table-hint">Pomjerite tabelu vodoravno za sve podatke.</p>
  <div class="table-wrap" tabindex="0" role="region" aria-label="Pregled podataka"><table class="wide-table">
    <tr><th>Naslov</th><th>Tehnologije</th><th>Period</th><th>Rok prijave</th><th>Status</th><th>Akcije</th></tr>
    <c:forEach items="${data.items}" var="internship"><tr>
      <td><c:out value="${internship.title}"/><c:if test="${internship.status == 'DRAFT'}"><c:url var="edit" value="/internships/edit"><c:param name="id" value="${internship.internshipId}"/><c:param name="page" value="${data.page}"/></c:url><br><a href="<c:out value='${edit}'/>">Uredi nacrt</a></c:if></td>
      <td><c:forEach items="${internship.technologies}" var="technology" varStatus="loop"><c:if test="${not loop.first}">, </c:if><c:out value="${technology.name}"/></c:forEach></td>
      <td><c:out value="${internship.periodStartDate}"/> – <c:out value="${internship.periodEndDate}"/></td>
      <td><c:out value="${internship.applicationDeadline}"/></td>
      <td><span class="badge ${internship.status}"><c:choose><c:when test="${internship.status == 'DRAFT'}">Nacrt</c:when><c:when test="${internship.status == 'PUBLISHED'}">Objavljen</c:when><c:otherwise>Zatvoren</c:otherwise></c:choose></span></td>
      <td class="actions">
        <c:if test="${internship.status == 'DRAFT'}">
          <form method="post" action="${pageContext.request.contextPath}/internships/action">
            <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="id" value="${internship.internshipId}">
            <input type="hidden" name="action" value="publish">
            <input type="hidden" name="page" value="${data.page}">
            <button>Objavi</button>
          </form>
          <form method="post" action="${pageContext.request.contextPath}/internships/action" onsubmit="return confirm('Potvrđujete brisanje nacrta?');">
            <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="id" value="${internship.internshipId}">
            <input type="hidden" name="action" value="delete">
            <input type="hidden" name="page" value="${data.page}">
            <button class="danger">Obriši nacrt</button>
          </form>
        </c:if>
        <c:if test="${internship.status == 'PUBLISHED'}">
          <form method="post" action="${pageContext.request.contextPath}/internships/action">
            <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="id" value="${internship.internshipId}">
            <input type="hidden" name="action" value="close">
            <input type="hidden" name="page" value="${data.page}">
            <button class="secondary">Zatvori</button>
          </form>
        </c:if>
      </td>
    </tr></c:forEach>
  </table></div>
  <c:if test="${empty data.items}"><p class="empty">Nema oglasa za prikaz.</p></c:if>
  <div class="pages"><span>Stranica <c:out value="${data.page + 1}"/></span>
    <c:if test="${data.page gt 0}"><c:url var="previous" value="/internships"><c:param name="page" value="${data.page - 1}"/></c:url><a href="<c:out value='${previous}'/>">Prethodna</a></c:if>
    <c:if test="${(data.page + 1) * data.size lt data.total}"><c:url var="next" value="/internships"><c:param name="page" value="${data.page + 1}"/></c:url><a href="<c:out value='${next}'/>">Sljedeća</a></c:if>
  </div>
</section></main>
</body>
</html>
