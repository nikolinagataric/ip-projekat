package ba.prakse.company.web;

import ba.prakse.company.api.BackendException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.http.HttpResponse;

// Ovdje preuzimam fotografiju ili PDF kandidata preko ovlašćene backend rute.
@WebServlet("/applications/document/*")
public class ApplicationDocumentServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String[] parts = request.getPathInfo() == null ? new String[0] : request.getPathInfo().split("/");
        if (parts.length != 3 || !("photo".equals(parts[2]) || "pdf".equals(parts[2]))) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        Long applicationId = ApplicationsServlet.positiveId(parts[1]);
        if (applicationId == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        try {
            HttpResponse<byte[]> document = Support.api(getServletContext()).applicationDocument(
                    request.getSession(), applicationId, parts[2]);
            response.setHeader("Cache-Control", "no-store");
            response.setContentType(document.headers().firstValue("Content-Type")
                    .orElse("pdf".equals(parts[2]) ? "application/pdf" : "image/png"));
            if ("pdf".equals(parts[2])) response.setHeader("Content-Disposition", "attachment; filename=cv.pdf");
            response.getOutputStream().write(document.body());
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 404) response.sendError(HttpServletResponse.SC_NOT_FOUND);
            else ApplicationsServlet.expiredOrUnavailable(request, response, exception);
        } catch (Exception exception) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Dokument trenutno nije dostupan.");
        }
    }
}
