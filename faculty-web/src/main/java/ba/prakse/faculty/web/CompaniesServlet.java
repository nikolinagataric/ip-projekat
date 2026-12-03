package ba.prakse.faculty.web;

import ba.prakse.faculty.api.BackendException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// Ovdje učitavam stranicu kompanija s izabranim filterom aktivnosti.
@WebServlet("/companies")
public class CompaniesServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        int page = Support.page(request.getParameter("page"));
        try {
            request.setAttribute("data", Support.api(getServletContext()).companies(request.getSession(), page));
            String notice = request.getParameter("notice");
            String message = "created".equals(notice) ? "Kompanija je kreirana."
                    : "activation".equals(notice) ? "Aktivnost kompanije je izmijenjena."
                    : null;
            request.setAttribute("notice", message);
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 401 || exception.getStatusCode() == 403) {
                request.getSession().invalidate();
                response.sendRedirect(request.getContextPath() + "/login?notice=expired");
            } else response.sendError(503, "Backend trenutno nije dostupan.");
            return;
        } catch (Exception exception) { throw new ServletException(exception); }
        Support.view(request, response, "companies");
    }
}
