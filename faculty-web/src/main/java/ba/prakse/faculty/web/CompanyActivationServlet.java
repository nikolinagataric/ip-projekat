package ba.prakse.faculty.web;

import ba.prakse.faculty.api.BackendException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// Ovdje šaljem backendu odluku fakulteta o aktiviranju ili deaktiviranju kompanije.
@WebServlet("/companies/activation")
public class CompanyActivationServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!Support.valid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        int page = Support.page(request.getParameter("page"));
        try {
            long companyId = Long.parseLong(request.getParameter("companyId"));
            String activeValue = request.getParameter("active");
            if (companyId < 1 || !("true".equals(activeValue) || "false".equals(activeValue))) {
                throw new IllegalArgumentException();
            }

            Support.api(getServletContext()).activate(request.getSession(), companyId, Boolean.parseBoolean(activeValue));
            response.sendRedirect(request.getContextPath() + "/companies?notice=activation&page=" + page);
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 401 || exception.getStatusCode() == 403) {
                request.getSession().invalidate();
                response.sendRedirect(request.getContextPath() + "/login?notice=expired");
            } else if (exception.getStatusCode() == 400 || exception.getStatusCode() == 404 || exception.getStatusCode() == 409) {
                response.sendError(exception.getStatusCode(), exception.getMessage());
            } else {
                response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Backend trenutno nije dostupan.");
            }
        } catch (IllegalArgumentException exception) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
        } catch (Exception exception) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Backend trenutno nije dostupan.");
        }
    }
}
