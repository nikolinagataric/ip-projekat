package ba.prakse.company.web;

import ba.prakse.company.api.BackendException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// Ovdje učitavam detalj kandidata za JSP prikaz, uključujući njegov CV.
@WebServlet("/applications/detail")
public class ApplicationDetailServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        Long applicationId = ApplicationsServlet.positiveId(request.getParameter("id"));
        if (applicationId == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        try {
            request.setAttribute("detail", Support.api(getServletContext()).application(request.getSession(), applicationId));
            request.setAttribute("actionError", request.getSession().getAttribute("applicationActionError"));
            request.getSession().removeAttribute("applicationActionError");
            Support.view(request, response, "application-detail");
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 404) response.sendError(HttpServletResponse.SC_NOT_FOUND);
            else ApplicationsServlet.expiredOrUnavailable(request, response, exception);
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }
}
