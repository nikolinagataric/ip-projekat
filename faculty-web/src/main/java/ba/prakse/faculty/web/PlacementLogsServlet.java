package ba.prakse.faculty.web;

import ba.prakse.faculty.api.BackendException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

// Ovdje prikazujem realizacije i dnevnike i šaljem fakultetsku procjenu backendu.
@WebServlet("/placements")
public class PlacementLogsServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        try {
            Long id = positiveId(request.getParameter("id"));
            if (id == null) {
                request.setAttribute("data", Support.api(getServletContext()).placements(
                        request.getSession(), Support.page(request.getParameter("page"))));
            } else {
                detail(request, id);
                if ("evaluation-saved".equals(request.getParameter("notice"))) {
                    request.setAttribute("notice", "Ocjena fakulteta je sačuvana.");
                }
            }
            Support.view(request, response, "placements");
        } catch (BackendException exception) {
            expiredOrUnavailable(request, response, exception);
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        Long id = positiveId(request.getParameter("id"));
        if (id == null || !Support.valid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String gradeValue = request.getParameter("grade");
        String comment = request.getParameter("comment");
        Map<String, Object> draft = new LinkedHashMap<>();
        draft.put("grade", gradeValue == null ? "" : gradeValue);
        draft.put("comment", comment == null ? "" : comment);
        request.setAttribute("evaluationDraft", draft);
        try {
            int grade = Integer.parseInt(gradeValue);
            Support.api(getServletContext()).saveEvaluation(
                    request.getSession(), id, grade, comment == null || comment.isBlank() ? null : comment);
            response.sendRedirect(request.getContextPath() + "/placements?id=" + id + "&notice=evaluation-saved");
        } catch (NumberFormatException exception) {
            renderError(request, response, id, "Ocjena mora biti broj od 5 do 10.");
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 400 || exception.getStatusCode() == 409) {
                renderError(request, response, id, exception.getMessage());
            } else {
                expiredOrUnavailable(request, response, exception);
            }
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    private void detail(HttpServletRequest request, long placementId) throws Exception {
        request.setAttribute("placementId", placementId);
        request.setAttribute("placement", Support.api(getServletContext()).placement(request.getSession(), placementId));
        request.setAttribute("logs", Support.api(getServletContext()).weeklyLogs(request.getSession(), placementId));
        request.setAttribute("evaluations", Support.api(getServletContext()).evaluations(request.getSession(), placementId));
    }

    private void renderError(
            HttpServletRequest request,
            HttpServletResponse response,
            long placementId,
            String message
    ) throws ServletException, IOException {
        try {
            detail(request, placementId);
            request.setAttribute("error", message);
            Support.view(request, response, "placements");
        } catch (BackendException exception) {
            expiredOrUnavailable(request, response, exception);
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    private Long positiveId(String value) {
        try {
            long id = Long.parseLong(value);
            return id > 0 ? id : null;
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private void expiredOrUnavailable(
            HttpServletRequest request,
            HttpServletResponse response,
            BackendException exception
    ) throws IOException {
        if (exception.getStatusCode() == 401 || exception.getStatusCode() == 403) {
            request.getSession().invalidate();
            response.sendRedirect(request.getContextPath() + "/login?notice=expired");
        } else if (exception.getStatusCode() == 404) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } else {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        }
    }
}
