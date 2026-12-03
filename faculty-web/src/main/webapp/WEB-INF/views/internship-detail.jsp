<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="sr-Latn">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title><c:out value="${internship.title}"/></title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/site.css">
</head>
<body>
<c:set var="navSection" value="internships" scope="request"/>
<%@ include file="header.jspf" %>
<main class="shell workspace"><section class="card">
  <h1><c:out value="${internship.title}"/></h1>
  <dl class="details">
    <dt>Kompanija</dt><dd><c:out value="${internship.companyName}"/> (<c:out value="${internship.companyActive ? 'aktivna' : 'neaktivna'}"/>)</dd>
    <dt>Status</dt><dd><c:choose><c:when test="${internship.status == 'DRAFT'}">Nacrt</c:when><c:when test="${internship.status == 'PUBLISHED'}">Objavljen</c:when><c:otherwise>Zatvoren</c:otherwise></c:choose></dd>
    <dt>Tehnologije</dt><dd><c:forEach items="${internship.technologies}" var="technology" varStatus="loop"><c:if test="${not loop.first}">, </c:if><c:out value="${technology.name}"/></c:forEach></dd>
    <dt>Period</dt><dd><c:out value="${internship.periodStartDate}"/> – <c:out value="${internship.periodEndDate}"/></dd>
    <dt>Rok prijave</dt><dd><c:out value="${internship.applicationDeadline}"/></dd>
  </dl>
  <div class="internship-copy">
    <h2>Opis prakse</h2><p class="preserve"><c:out value="${internship.description}"/></p>
    <h2>Zahtjevi</h2><p class="preserve"><c:out value="${empty internship.requirements ? 'Nisu navedeni.' : internship.requirements}"/></p>
    <h2>Ograničenja</h2><p class="preserve"><c:out value="${empty internship.restrictions ? 'Nisu navedena.' : internship.restrictions}"/></p>
  </div>
  <c:url var="back" value="/internships"><c:param name="status" value="${param.status}"/><c:param name="technologyId" value="${param.technologyId}"/><c:param name="page" value="${param.page}"/></c:url>
  <p><a class="button secondary" href="<c:out value='${back}'/>">Nazad na oglase</a></p>
</section></main>
</body>
</html>
