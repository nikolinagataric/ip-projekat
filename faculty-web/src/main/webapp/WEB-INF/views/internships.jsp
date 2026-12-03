<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="sr-Latn">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Oglasi</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/site.css">
</head>
<body>
<c:set var="navSection" value="internships" scope="request"/>
<%@ include file="header.jspf" %>
<main class="shell workspace"><section class="card">
  <h1>Oglasi za praksu</h1>
  <form method="get" class="row">
    <label class="field">Status
      <select name="status">
        <option value="">Svi statusi</option>
        <option value="DRAFT" ${status == 'DRAFT' ? 'selected' : ''}>Nacrt</option>
        <option value="PUBLISHED" ${status == 'PUBLISHED' ? 'selected' : ''}>Objavljen</option>
        <option value="CLOSED" ${status == 'CLOSED' ? 'selected' : ''}>Zatvoren</option>
      </select>
    </label>
    <label class="field">Tehnologija
      <select name="technologyId">
        <option value="">Sve tehnologije</option>
        <c:forEach items="${technologies}" var="technology">
          <option value="${technology.technologyId}" ${technology.technologyId == technologyId ? 'selected' : ''}><c:out value="${technology.name}"/></option>
        </c:forEach>
      </select>
    </label>
    <button>Primijeni filtere</button>
  </form>
  <p class="total">Ukupno: <c:out value="${data.total}"/></p>
  <p class="table-hint">Pomjerite tabelu vodoravno za sve podatke.</p>
  <div class="table-wrap" tabindex="0" role="region" aria-label="Pregled podataka"><table class="wide-table faculty-internship-table">
    <tr><th>Naslov</th><th>Kompanija</th><th>Tehnologije</th><th>Period</th><th>Rok prijave</th><th>Status</th><th>Aktivnost kompanije</th></tr>
    <c:forEach items="${data.items}" var="internship"><tr>
      <td><c:url var="detail" value="/internships/detail"><c:param name="id" value="${internship.internshipId}"/><c:param name="status" value="${status}"/><c:param name="technologyId" value="${technologyId}"/><c:param name="page" value="${data.page}"/></c:url><a href="<c:out value='${detail}'/>"><c:out value="${internship.title}"/></a></td>
      <td><c:out value="${internship.companyName}"/></td>
      <td><c:forEach items="${internship.technologies}" var="technology" varStatus="loop"><c:if test="${not loop.first}">, </c:if><c:out value="${technology.name}"/></c:forEach></td>
      <td><c:out value="${internship.periodStartDate}"/> – <c:out value="${internship.periodEndDate}"/></td>
      <td><c:out value="${internship.applicationDeadline}"/></td>
      <td><span class="badge ${internship.status}"><c:choose><c:when test="${internship.status == 'DRAFT'}">Nacrt</c:when><c:when test="${internship.status == 'PUBLISHED'}">Objavljen</c:when><c:otherwise>Zatvoren</c:otherwise></c:choose></span></td>
      <td><c:out value="${internship.companyActive ? 'Aktivna' : 'Neaktivna'}"/></td>
    </tr></c:forEach>
  </table></div>
  <c:if test="${empty data.items}"><p class="empty">Nema oglasa za prikaz.</p></c:if>
  <div class="pages"><span>Stranica <c:out value="${data.page + 1}"/></span>
    <c:if test="${data.page gt 0}"><c:url var="previous" value="/internships"><c:param name="status" value="${status}"/><c:param name="technologyId" value="${technologyId}"/><c:param name="page" value="${data.page - 1}"/></c:url><a href="<c:out value='${previous}'/>">Prethodna</a></c:if>
    <c:if test="${(data.page + 1) * data.size lt data.total}"><c:url var="next" value="/internships"><c:param name="status" value="${status}"/><c:param name="technologyId" value="${technologyId}"/><c:param name="page" value="${data.page + 1}"/></c:url><a href="<c:out value='${next}'/>">Sljedeća</a></c:if>
  </div>
</section></main>
</body>
</html>
