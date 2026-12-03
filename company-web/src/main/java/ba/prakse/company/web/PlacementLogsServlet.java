package ba.prakse.company.web;

import ba.prakse.company.api.BackendException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

// Ovdje prikazujem realizacije i dnevnike kompanije i šaljem njenu procjenu backendu.
@WebServlet("/placements")
public class PlacementLogsServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        try {
            Long id = ApplicationsServlet.positiveId(request.getParameter("id"));
            if (id == null) {
                request.setAttribute("data", Support.api(getServletContext()).placements(
                        request.getSession(), Support.page(request.getParameter("page"))));
            }
            else {
                detail(request, id);
                if ("evaluation-saved".equals(request.getParameter("notice"))) {
                    request.setAttribute("notice", "Procjena kompanije je sačuvana.");
                }
            }
            Support.view(request, response, "placements");
        } catch (BackendException exception) {
            ApplicationsServlet.expiredOrUnavailable(request, response, exception);
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        Long id = ApplicationsServlet.positiveId(request.getParameter("id"));
        if (id == null || !Support.valid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String gradeValue = request.getParameter("grade");
        String comment = request.getParameter("comment");
        request.setAttribute("evaluationDraft", Map.of(
                "grade", gradeValue == null ? "" : gradeValue,
                "comment", comment == null ? "" : comment));
        try {
            int grade = Integer.parseInt(gradeValue);
            Support.api(getServletContext()).saveEvaluation(request.getSession(), id, grade, comment);
            response.sendRedirect(request.getContextPath() + "/placements?id=" + id + "&notice=evaluation-saved");
        } catch (NumberFormatException exception) {
            renderError(request, response, id, "Ocjena mora biti broj od 1 do 5.");
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 400 || exception.getStatusCode() == 409) {
                renderError(request, response, id, exception.getMessage());
            } else {
                ApplicationsServlet.expiredOrUnavailable(request, response, exception);
            }
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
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
            ApplicationsServlet.expiredOrUnavailable(request, response, exception);
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    private void detail(HttpServletRequest request, long placementId) throws Exception {
        request.setAttribute("placementId", placementId);
        request.setAttribute("placement", Support.api(getServletContext()).placement(request.getSession(), placementId));
        request.setAttribute("logs", Support.api(getServletContext()).weeklyLogs(request.getSession(), placementId));
        request.setAttribute("evaluation", Support.api(getServletContext()).evaluation(request.getSession(), placementId));
    }
}
