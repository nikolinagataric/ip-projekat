package ba.prakse.company.web;

import ba.prakse.company.api.BackendException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// Ovdje preuzimam potvrđenu odluku kompanije i šaljem je backendu.
@WebServlet("/applications/action")
public class ApplicationActionServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!Support.valid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        Long applicationId = ApplicationsServlet.positiveId(request.getParameter("id"));
        String status = ApplicationsServlet.status(request.getParameter("status"));
        if (applicationId == null || !("ACCEPTED".equals(status) || "REJECTED".equals(status))) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        try {
            Support.api(getServletContext()).decideApplication(request.getSession(), applicationId, status);
            response.sendRedirect(request.getContextPath() + "/applications/detail?id=" + applicationId);
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 400 || exception.getStatusCode() == 409) {
                request.getSession().setAttribute("applicationActionError", exception.getMessage());
                response.sendRedirect(request.getContextPath() + "/applications/detail?id=" + applicationId);
            } else if (exception.getStatusCode() == 404) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            } else {
                ApplicationsServlet.expiredOrUnavailable(request, response, exception);
            }
        } catch (Exception exception) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Backend trenutno nije dostupan.");
        }
    }
}
