<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!doctype html>
<html lang="sr-Latn">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Dnevnici prakse</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/site.css">
</head>
<body>
<c:set var="navSection" value="placements" scope="request"/>
<%@ include file="header.jspf" %>
<main class="shell workspace"><section class="card">
  <c:choose>
    <c:when test="${empty placementId}">
      <h1>Realizacije i dnevnici</h1>
      <p class="table-hint">Pomjerite tabelu vodoravno za sve podatke.</p>
  <div class="table-wrap" tabindex="0" role="region" aria-label="Pregled podataka"><table><thead><tr><th>Student</th><th>Oglas</th><th>Period</th></tr></thead><tbody>
      <c:forEach items="${data.items}" var="p"><tr>
        <td><a href="${pageContext.request.contextPath}/placements?id=${p.placementId}"><c:out value="${p.studentName}"/></a></td>
        <td><c:out value="${p.internshipTitle}"/></td>
        <td><c:out value="${p.periodStartDate}"/> – <c:out value="${p.periodEndDate}"/></td>
      </tr></c:forEach>
      </tbody></table></div>
      <c:if test="${empty data.items}"><p class="empty">Nema realizacija za pregled.</p></c:if>
      <div class="pages"><span>Stranica <c:out value="${data.page + 1}"/></span>
        <c:if test="${data.page gt 0}"><c:url var="previous" value="/placements"><c:param name="page" value="${data.page - 1}"/></c:url><a href="<c:out value='${previous}'/>">Prethodna</a></c:if>
        <c:if test="${(data.page + 1) * data.size lt data.total}"><c:url var="next" value="/placements"><c:param name="page" value="${data.page + 1}"/></c:url><a href="<c:out value='${next}'/>">Sljedeća</a></c:if>
      </div>
    </c:when>
    <c:otherwise>
      <a href="${pageContext.request.contextPath}/placements">Nazad na realizacije</a>
      <h1>Završni pregled prakse</h1>
      <dl class="details placement-context">
        <dt>Student</dt><dd><c:out value="${placement.studentName}"/></dd>
        <dt>Kompanija</dt><dd><c:out value="${placement.companyName}"/></dd>
        <dt>Oglas</dt><dd><c:out value="${placement.internshipTitle}"/></dd>
        <dt>Period prakse</dt><dd><c:out value="${placement.periodStartDate}"/> – <c:out value="${placement.periodEndDate}"/></dd>
      </dl>
      <c:if test="${not empty notice}"><p class="notice"><c:out value="${notice}"/></p></c:if>
      <c:if test="${not empty error}"><p class="error" role="alert"><c:out value="${error}"/></p></c:if>
      <section class="evaluation-section">
        <h2>Procjena kompanije</h2>
        <c:set var="companyEvaluation" value="${evaluation.companyEvaluation}"/>
        <c:choose>
          <c:when test="${empty companyEvaluation}"><p class="muted">Procjena još nije unesena.</p></c:when>
          <c:otherwise>
            <p><strong>Ocjena (1–5):</strong> <c:out value="${companyEvaluation.grade}"/></p>
            <p class="preserve"><strong>Komentar:</strong><br><c:out value="${companyEvaluation.comment}"/></p>
            <p class="hint">Posljednja izmjena: <c:out value="${fn:replace(companyEvaluation.updatedAt, 'T', ' ')}"/></p>
          </c:otherwise>
        </c:choose>
        <c:set var="gradeValue" value="${empty evaluationDraft ? companyEvaluation.grade : evaluationDraft.grade}"/>
        <c:set var="commentValue" value="${empty evaluationDraft ? companyEvaluation.comment : evaluationDraft.comment}"/>
        <form method="post" class="evaluation-form" data-confirm-discard="true">
          <input type="hidden" name="csrf" value="<c:out value='${csrfToken}'/>">
          <input type="hidden" name="id" value="<c:out value='${placementId}'/>">
          <fieldset>
            <legend>${empty companyEvaluation ? 'Unos procjene' : 'Izmjena procjene'}</legend>
            <label>Ocjena od 1 do 5
              <input type="number" name="grade" min="1" max="5" required value="<c:out value='${gradeValue}'/>">
            </label>
            <label>Komentar
              <textarea name="comment" maxlength="10000" required><c:out value="${commentValue}"/></textarea>
            </label>
            <button>Sačuvaj procjenu</button>
          </fieldset>
        </form>
      </section>
      <h2>Sedmični dnevnik</h2>
      <p class="hint">Prikaz je samo za čitanje. Tekst unosi student.</p>
      <c:forEach items="${logs}" var="log"><article class="weekly-log-entry">
        <h2>Sedmica od <c:out value="${log.weekStartDate}"/></h2>
        <h3>Aktivnosti</h3><p><c:out value="${log.activities}"/></p>
        <c:if test="${not empty log.learnings}"><h3>Šta je naučeno</h3><p><c:out value="${log.learnings}"/></p></c:if>
        <c:if test="${not empty log.obstacles}"><h3>Prepreke</h3><p><c:out value="${log.obstacles}"/></p></c:if>
      </article></c:forEach>
      <c:if test="${empty logs}"><p class="empty">Za ovu realizaciju nema unesenih sedmičnih zapisa.</p></c:if>
    </c:otherwise>
  </c:choose>
</section></main>
<script>
  (() => {
    const form = document.querySelector('[data-confirm-discard]');
    if (!form) return;
    const initial = new FormData(form);
    const changed = () => form.grade.value !== initial.get('grade') || form.comment.value !== initial.get('comment');
    let submitting = false;
    form.addEventListener('submit', event => {
      if (submitting) { event.preventDefault(); return; }
      submitting = true;
      form.querySelector('button').disabled = true;
    });
    form.addEventListener('formdata', () => {
      if (submitting) form.querySelector('fieldset').disabled = true;
    });
    window.addEventListener('beforeunload', event => {
      if (!submitting && changed()) {
        event.preventDefault();
        event.returnValue = '';
      }
    });
    document.querySelectorAll('a').forEach(link => link.addEventListener('click', event => {
      if (!submitting && changed() && !window.confirm('Odbaciti neposlanu procjenu?')) event.preventDefault();
    }));
  })();
</script>
</body>
</html>
