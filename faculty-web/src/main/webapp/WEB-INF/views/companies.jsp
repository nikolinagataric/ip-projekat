<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="sr-Latn">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Kompanije</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/site.css">
</head>
<body>
<c:set var="navSection" value="companies" scope="request"/>
<%@ include file="header.jspf" %>
<main class="shell workspace">
  <c:if test="${not empty notice}">
    <p class="notice"><c:out value="${notice}"/></p>
  </c:if>
  <section class="card">
    <div class="page-heading"><h1>Kompanije</h1><a class="button" href="${pageContext.request.contextPath}/companies/new">Nova kompanija</a></div>
    <p class="total">Ukupno: <c:out value="${data.total}"/></p>
    <p class="table-hint">Pomjerite tabelu vodoravno za sve podatke.</p>
  <div class="table-wrap" tabindex="0" role="region" aria-label="Pregled podataka">
      <table>
        <tr>
          <th>Naziv</th>
          <th>Korisnik</th>
          <th>Status</th>
          <th>Akcija</th>
        </tr>
        <c:forEach items="${data.items}" var="company">
          <tr>
            <td><c:out value="${company.companyName}"/></td>
            <td><c:out value="${company.username}"/></td>
            <td><span class="badge ${company.active ? '' : 'off'}"><c:out value="${company.active ? 'Aktivna' : 'Neaktivna'}"/></span></td>
            <td>
              <form method="post" action="${pageContext.request.contextPath}/companies/activation"
                    onsubmit="return ${company.active ? 'confirm(\'Potvrđujete deaktivaciju?\')' : 'true'};">
                <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="companyId" value="${company.companyId}">
                <input type="hidden" name="active" value="${not company.active}">
                <input type="hidden" name="page" value="${data.page}">
                <button class="secondary">${company.active ? 'Deaktiviraj' : 'Aktiviraj'}</button>
              </form>
            </td>
          </tr>
        </c:forEach>
      </table>
    </div>
    <c:if test="${empty data.items}">
      <p class="empty">Nema kompanija za prikaz.</p>
    </c:if>
    <div class="pages"><span>Stranica <c:out value="${data.page + 1}"/></span>
    <c:if test="${data.page gt 0}">
      <c:url var="previous" value="/companies">
        <c:param name="page" value="${data.page - 1}"/>
      </c:url>
      <a href="<c:out value='${previous}'/>">Prethodna</a>
    </c:if>
    <c:if test="${(data.page + 1) * data.size lt data.total}">
      <c:url var="next" value="/companies">
        <c:param name="page" value="${data.page + 1}"/>
      </c:url>
      <a href="<c:out value='${next}'/>">Sljedeća</a>
    </c:if>
    </div>
  </section>
</main>
</body>
</html>
