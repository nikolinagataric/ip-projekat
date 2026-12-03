<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="sr-Latn">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Prijava kandidata</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/site.css">
</head>
<body>
<c:set var="navSection" value="applications" scope="request"/>
<%@ include file="header.jspf" %>
<main class="shell workspace">
<section class="card">
<a class="button secondary" href="${pageContext.request.contextPath}/applications">Nazad na kandidate</a>
<header class="candidate-heading">
<h1>
<c:out value="${detail.application.firstName}"/>
<c:out value="${detail.application.lastName}"/>
</h1>
<c:if test="${not empty actionError}">
<p class="error">
<c:out value="${actionError}"/>
</p>
</c:if>
<dl class="detail-list">
<dt>Indeks</dt>
<dd>
<c:out value="${detail.application.indexNumber}"/>
</dd>
<dt>Oglas</dt>
<dd>
<c:out value="${detail.application.internshipTitle}"/>
</dd>
<dt>Period</dt>
<dd>
<c:out value="${detail.application.periodStartDate}"/> – <c:out value="${detail.application.periodEndDate}"/>
</dd>
<dt>Status</dt>
<dd>
<span class="badge ${detail.application.status}">
<c:choose>
<c:when test="${detail.application.status == 'PENDING'}">Na čekanju</c:when>
<c:when test="${detail.application.status == 'ACCEPTED'}">Prihvaćena</c:when>
<c:otherwise>Odbijena</c:otherwise>
</c:choose>
</span>
</dd>
<dt>Poslano</dt>
<dd>
<c:out value="${detail.application.appliedAt}"/>
</dd>
</dl>
</header>
<div class="candidate-layout">
<div class="cv-document">
<h2>CV kandidata</h2>
<p class="hint">Prikaz je trenutni CV kandidata; kasnije izmjene CV-a ovdje se odražavaju.</p>
<c:if test="${detail.cv.hasPhoto}">
<img class="candidate-photo" src="${pageContext.request.contextPath}/applications/document/${detail.application.applicationId}/photo" alt="Fotografija kandidata" onerror="this.hidden=true">
</c:if>
<p>
<a class="button secondary" href="${pageContext.request.contextPath}/applications/document/${detail.application.applicationId}/pdf">Preuzmi CV kao PDF</a>
</p>
<c:set var="profile" value="${detail.cv.profile}"/>
<section>
<h2>Profil</h2>
<dl class="detail-list">
<dt>E-pošta</dt>
<dd>
<c:out value="${profile.email}"/>
</dd>
<dt>Telefon</dt>
<dd>
<c:out value="${profile.phoneNumber}"/>
</dd>
<dt>Adresa</dt>
<dd>
<c:out value="${profile.address}"/>
</dd>
</dl>
</section>
<section>
<h2>Vještine</h2>
<ul>
<c:forEach items="${detail.cv.skills}" var="skill">
<li>
<c:out value="${skill.skillName}"/>
<c:if test="${not empty skill.proficiencyLevel}">— <c:out value="${skill.proficiencyLevel}"/>
</c:if>
</li>
</c:forEach>
</ul>
<c:if test="${empty detail.cv.skills}">
<p class="muted">Vještine nisu unesene.</p>
</c:if>
</section>
<section>
<h2>Kvalifikacije</h2>
<ul>
<c:forEach items="${detail.cv.qualifications}" var="item">
<li>
<c:out value="${item.institutionName}"/> — <c:out value="${item.title}"/>
</li>
</c:forEach>
</ul>
<c:if test="${empty detail.cv.qualifications}">
<p class="muted">Kvalifikacije nisu unesene.</p>
</c:if>
</section>
<section>
<h2>Iskustva</h2>
<ul>
<c:forEach items="${detail.cv.experiences}" var="item">
<li>
<c:out value="${item.organizationName}"/> — <c:out value="${item.positionTitle}"/>
</li>
</c:forEach>
</ul>
<c:if test="${empty detail.cv.experiences}">
<p class="muted">Iskustva nisu unesena.</p>
</c:if>
</section>
<section>
<h2>Interesovanja</h2>
<ul>
<c:forEach items="${detail.cv.interests}" var="item">
<li>
<c:out value="${item.interestName}"/>
</li>
</c:forEach>
</ul>
<c:if test="${empty detail.cv.interests}">
<p class="muted">Interesovanja nisu unesena.</p>
</c:if>
</section>
</div>
<aside class="decision-panel">
<h2>Odluka o prijavi</h2>
<c:if test="${detail.application.status == 'PENDING'}">
<div>
<form method="post" action="${pageContext.request.contextPath}/applications/action" data-decision="Prihvatiti" data-candidate="<c:out value='${detail.application.firstName} ${detail.application.lastName}'/>" data-internship="<c:out value='${detail.application.internshipTitle}'/>">
<input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
<input type="hidden" name="id" value="${detail.application.applicationId}">
<input type="hidden" name="status" value="ACCEPTED">
<button>Prihvati prijavu</button>
</form>
<form method="post" action="${pageContext.request.contextPath}/applications/action" data-decision="Odbiti" data-candidate="<c:out value='${detail.application.firstName} ${detail.application.lastName}'/>" data-internship="<c:out value='${detail.application.internshipTitle}'/>">
<input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
<input type="hidden" name="id" value="${detail.application.applicationId}">
<input type="hidden" name="status" value="REJECTED">
<button class="danger">Odbij prijavu</button>
</form>
</div>
</c:if>
<c:if test="${detail.application.status == 'ACCEPTED'}">
<p class="notice">Prijava je prihvaćena. Realizacija je nastala za period <c:out value="${detail.application.placement.periodStartDate}"/> – <c:out value="${detail.application.placement.periodEndDate}"/>.</p>
</c:if>
<c:if test="${detail.application.status == 'REJECTED'}">
<p>Prijava je odbijena.</p>
</c:if>
</aside>
</div>
</section>
</main>
<script>
  document.querySelectorAll('[data-decision]').forEach(form => {
    form.addEventListener('submit', event => {
      const button = form.querySelector('button');
      if (button.disabled || !window.confirm(`\${form.dataset.decision} kandidata \${form.dataset.candidate} za oglas \${form.dataset.internship}?`)) {
        event.preventDefault();
        return;
      }
      button.disabled = true;
    });
  });
</script>
</body>
</html>
