<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="sr-Latn">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Kandidati</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/site.css">
</head>
<body>
<c:set var="navSection" value="applications" scope="request"/>
<%@ include file="header.jspf" %>
<main class="shell workspace">
<section class="card">
<h1>Kandidati</h1>
<form method="get" class="row">
<label class="field">Oglas<select name="internshipId">
<option value="">Svi oglasi</option>
<c:forEach items="${internships.items}" var="internship">
<option value="${internship.internshipId}" ${internshipId == internship.internshipId ? 'selected' : ''}>
<c:out value="${internship.title}"/>
</option>
</c:forEach>
</select>
</label>
<label class="field">Status<select name="status">
<option value="">Sve prijave</option>
<option value="PENDING" ${status == 'PENDING' ? 'selected' : ''}>Na čekanju</option>
<option value="ACCEPTED" ${status == 'ACCEPTED' ? 'selected' : ''}>Prihvaćene</option>
<option value="REJECTED" ${status == 'REJECTED' ? 'selected' : ''}>Odbijene</option>
</select>
</label>
<button>Primijeni</button>
</form>
<p class="total">Ukupno: <c:out value="${data.total}"/>
</p>
<c:choose>
<c:when test="${empty data.items}">
<p class="empty">Nema prijava za prikaz.</p>
</c:when>
<c:otherwise>
<p class="table-hint">Pomjerite tabelu vodoravno za sve podatke.</p>
<div class="table-wrap" tabindex="0" role="region" aria-label="Pregled podataka">
<table class="candidates-table">
<tr>
<th>Kandidat</th>
<th>Indeks</th>
<th>Oglas</th>
<th>Status</th>
<th>Poslano</th>
</tr>
<c:forEach items="${data.items}" var="application">
<c:url var="detail" value="/applications/detail">
<c:param name="id" value="${application.applicationId}"/>
</c:url>
<tr>
<td>
<a href="<c:out value='${detail}'/>">
<c:out value="${application.firstName}"/>
<c:out value="${application.lastName}"/>
</a>
</td>
<td>
<c:out value="${application.indexNumber}"/>
</td>
<td>
<c:out value="${application.internshipTitle}"/>
</td>
<td>
<span class="badge ${application.status}">
<c:choose>
<c:when test="${application.status == 'PENDING'}">Na čekanju</c:when>
<c:when test="${application.status == 'ACCEPTED'}">Prihvaćena</c:when>
<c:otherwise>Odbijena</c:otherwise>
</c:choose>
</span>
</td>
<td>
<c:out value="${application.appliedAt}"/>
</td>
</tr>
</c:forEach>
</table>
</div>
</c:otherwise>
</c:choose>
<div class="pages">
<span>Stranica <c:out value="${data.page + 1}"/>
</span>
<c:if test="${data.page gt 0}">
<c:url var="previous" value="/applications">
<c:param name="internshipId" value="${internshipId}"/>
<c:param name="status" value="${status}"/>
<c:param name="page" value="${data.page - 1}"/>
</c:url>
<a href="${previous}">Prethodna</a>
</c:if>
<c:if test="${(data.page + 1) * data.size lt data.total}">
<c:url var="next" value="/applications">
<c:param name="internshipId" value="${internshipId}"/>
<c:param name="status" value="${status}"/>
<c:param name="page" value="${data.page + 1}"/>
</c:url>
<a href="${next}">Sljedeća</a>
</c:if>
</div>
</section>
</main>
</body>
</html>
