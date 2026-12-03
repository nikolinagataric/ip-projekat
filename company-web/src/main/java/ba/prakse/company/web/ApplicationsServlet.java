package ba.prakse.company.web;

import ba.prakse.company.api.BackendException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// Ovdje učitavam kandidate za izabrani oglas, prema stranicama i statusnom filteru.
@WebServlet("/applications")
public class ApplicationsServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        Long internshipId = positiveId(request.getParameter("internshipId"));
        String status = status(request.getParameter("status"));
        if ((request.getParameter("internshipId") != null
                && !request.getParameter("internshipId").isBlank() && internshipId == null)
                || (request.getParameter("status") != null
                && !request.getParameter("status").isBlank() && status == null)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        try {
            request.setAttribute("internships", Support.api(getServletContext()).internships(request.getSession(), 0));
            request.setAttribute("data", Support.api(getServletContext()).applications(
                    request.getSession(), internshipId, status, Support.page(request.getParameter("page"))));
            request.setAttribute("internshipId", internshipId);
            request.setAttribute("status", status);
            Support.view(request, response, "applications");
        } catch (BackendException exception) {
            expiredOrUnavailable(request, response, exception);
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    static void expiredOrUnavailable(HttpServletRequest request, HttpServletResponse response, BackendException exception)
            throws IOException {
        if (exception.getStatusCode() == 401 || exception.getStatusCode() == 403) {
            request.getSession().invalidate();
            response.sendRedirect(request.getContextPath() + "/login?notice=expired");
        } else {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Backend trenutno nije dostupan.");
        }
    }

    static Long positiveId(String value) {
        try {
            long id = Long.parseLong(value);
            return id > 0 ? id : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    static String status(String value) {
        if (value == null || value.isBlank()) return null;
        return "PENDING".equals(value) || "ACCEPTED".equals(value) || "REJECTED".equals(value) ? value : null;
    }
}
