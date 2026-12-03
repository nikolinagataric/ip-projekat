package ba.prakse.faculty.web;

import ba.prakse.faculty.api.BackendException;
import ba.prakse.faculty.dto.ApiModels.ImportResult;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;

// Ovdje preuzimam CSV iz forme, šaljem ga backendu i prikazujem rezultat uvoza.
@WebServlet("/students/import")
@MultipartConfig(maxFileSize = 1_048_576, maxRequestSize = 1_100_000)
public class StudentImportServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        Support.view(request, response, "student-import");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        if (!Support.valid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            Part file = request.getPart("file");
            if (file == null || file.getSize() == 0) {
                show(request, response, "Izaberite CSV datoteku.");
                return;
            }
            ImportResult result = Support.api(getServletContext()).importStudents(
                    request.getSession(), file.getInputStream().readAllBytes());
            request.setAttribute("notice", "Uvezeno studenata: " + result.getCreated() + ".");
            Support.view(request, response, "student-import");
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 400 || exception.getStatusCode() == 409
                    || exception.getStatusCode() == 413) {
                show(request, response, exception.getMessage());
            } else {
                StudentsServlet.handleBackend(request, response, exception);
            }
        } catch (IllegalStateException exception) {
            show(request, response, "CSV datoteka može imati najviše 1 MiB.");
        } catch (Exception exception) {
            response.sendError(503, "Backend trenutno nije dostupan.");
        }
    }

    private void show(HttpServletRequest request, HttpServletResponse response, String error)
            throws IOException, ServletException {
        request.setAttribute("error", error);
        Support.view(request, response, "student-import");
    }
}
