package ba.prakse.faculty.web;

import ba.prakse.faculty.api.BackendException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// Ovdje učitavam jednu stranicu fakultetske liste studenata.
@WebServlet("/students")
public class StudentsServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        String active = trimmed(request.getParameter("active"));
        if (active != null && !active.equals("true") && !active.equals("false")) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        try {
            int page = Support.page(request.getParameter("page"));
            request.setAttribute("active", active);
            request.setAttribute("data", Support.api(getServletContext()).students(
                    request.getSession(), active, page));
            request.setAttribute("notice", notice(request.getParameter("notice")));
            Support.view(request, response, "students");
        } catch (BackendException exception) {
            handleBackend(request, response, exception);
        } catch (Exception exception) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Backend trenutno nije dostupan.");
        }
    }

    private String notice(String value) {
        if ("deleted".equals(value)) return "Student je obrisan.";
        return null;
    }

    private String trimmed(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        return value.trim();
    }

    static void handleBackend(HttpServletRequest request, HttpServletResponse response, BackendException exception)
            throws IOException {
        if (exception.getStatusCode() == 401 || exception.getStatusCode() == 403) {
            request.getSession().invalidate();
            response.sendRedirect(request.getContextPath() + "/login?notice=expired");
        } else {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Backend trenutno nije dostupan.");
        }
    }
}
