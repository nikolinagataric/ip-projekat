package ba.prakse.company.web;

import ba.prakse.company.api.BackendException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// Ovdje šaljem zahtjev za objavu, zatvaranje ili brisanje oglasa.
@WebServlet("/internships/action")
public class InternshipActionServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!Support.valid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        Long internshipId = positiveId(request.getParameter("id"));
        String action = request.getParameter("action");
        if (internshipId == null || !("publish".equals(action) || "close".equals(action) || "delete".equals(action))) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        try {
            if ("publish".equals(action)) {
                Support.api(getServletContext()).publishInternship(request.getSession(), internshipId);
            } else if ("close".equals(action)) {
                Support.api(getServletContext()).closeInternship(request.getSession(), internshipId);
            } else {
                Support.api(getServletContext()).deleteInternship(request.getSession(), internshipId);
            }
            response.sendRedirect(listUrl(request, action));
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 401 || exception.getStatusCode() == 403) {
                request.getSession().invalidate();
                response.sendRedirect(request.getContextPath() + "/login?notice=expired");
            } else if (exception.getStatusCode() == 404) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            } else if (exception.getStatusCode() == 400 || exception.getStatusCode() == 409) {
                request.getSession().setAttribute("internshipActionError", exception.getMessage());
                response.sendRedirect(listUrl(request, null));
            } else {
                response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Backend trenutno nije dostupan.");
            }
        } catch (Exception exception) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Backend trenutno nije dostupan.");
        }
    }

    private Long positiveId(String value) {
        try {
            long id = Long.parseLong(value);
            return id > 0 ? id : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private String listUrl(HttpServletRequest request, String notice) {
        int page = Support.page(request.getParameter("page"));
        String url = request.getContextPath() + "/internships?page=" + page;
        if (notice != null) {
            url += "&notice=" + notice;
        }
        return url;
    }
}
