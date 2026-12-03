package ba.prakse.company.web;

import ba.prakse.company.api.BackendException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// Ovdje učitavam kompanijine oglase i predajem stranicu rezultata JSP-u.
@WebServlet("/internships")
public class InternshipsServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        try {
            request.setAttribute("data", Support.api(getServletContext()).internships(
                    request.getSession(), Support.page(request.getParameter("page"))));
            String notice = request.getParameter("notice");
            request.setAttribute("notice", "created".equals(notice) ? "Nacrt oglasa je kreiran."
                    : "updated".equals(notice) ? "Nacrt oglasa je izmijenjen."
                    : "publish".equals(notice) ? "Oglas je objavljen."
                    : "close".equals(notice) ? "Oglas je zatvoren."
                    : "delete".equals(notice) ? "Nacrt oglasa je obrisan."
                    : null);
            request.setAttribute("actionError", request.getSession().getAttribute("internshipActionError"));
            request.getSession().removeAttribute("internshipActionError");
            Support.view(request, response, "internships");
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 401 || exception.getStatusCode() == 403) {
                request.getSession().invalidate();
                response.sendRedirect(request.getContextPath() + "/login?notice=expired");
            } else {
                response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Backend trenutno nije dostupan.");
            }
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }
}
