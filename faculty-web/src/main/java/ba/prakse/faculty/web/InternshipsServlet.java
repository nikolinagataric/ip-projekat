package ba.prakse.faculty.web;

import ba.prakse.faculty.api.BackendException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;

// Ovdje učitavam stranicu oglasa uz postojeće fakultetske filtere.
@WebServlet("/internships")
public class InternshipsServlet extends HttpServlet {
    private static final Set<String> STATUSES = Set.of("DRAFT", "PUBLISHED", "CLOSED");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        String status = optionalText(request.getParameter("status"));
        String technologyId = optionalText(request.getParameter("technologyId"));
        if (status != null && !STATUSES.contains(status)
                || technologyId != null && !positiveNumber(technologyId)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        try {
            request.setAttribute("status", status);
            request.setAttribute("technologyId", technologyId);
            request.setAttribute("technologies", Support.api(getServletContext()).technologies(request.getSession()));
            request.setAttribute("data", Support.api(getServletContext()).internships(
                    request.getSession(), status, technologyId, Support.page(request.getParameter("page"))));
            Support.view(request, response, "internships");
        } catch (BackendException exception) {
            handleBackendFailure(request, response, exception);
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    private String optionalText(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private boolean positiveNumber(String value) {
        try {
            return Long.parseLong(value) > 0;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    private void handleBackendFailure(HttpServletRequest request, HttpServletResponse response,
            BackendException exception) throws IOException {
        if (exception.getStatusCode() == 401 || exception.getStatusCode() == 403) {
            request.getSession().invalidate();
            response.sendRedirect(request.getContextPath() + "/login?notice=expired");
            return;
        }
        response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Backend trenutno nije dostupan.");
    }
}
