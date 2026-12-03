package ba.prakse.faculty.web;

import ba.prakse.faculty.api.BackendException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// Ovdje učitavam izabrani oglas s backenda i šaljem ga JSP stranici s detaljima.
@WebServlet("/internships/detail")
public class InternshipDetailServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        Long internshipId = positiveId(request.getParameter("id"));
        if (internshipId == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        try {
            request.setAttribute("internship", Support.api(getServletContext()).internship(
                    request.getSession(), internshipId));
            Support.view(request, response, "internship-detail");
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 401 || exception.getStatusCode() == 403) {
                request.getSession().invalidate();
                response.sendRedirect(request.getContextPath() + "/login?notice=expired");
            } else if (exception.getStatusCode() == 404) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            } else {
                response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Backend trenutno nije dostupan.");
            }
        } catch (Exception exception) {
            throw new ServletException(exception);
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
}
