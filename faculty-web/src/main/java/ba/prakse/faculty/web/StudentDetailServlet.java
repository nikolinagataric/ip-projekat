package ba.prakse.faculty.web;

import ba.prakse.faculty.api.BackendException;
import ba.prakse.faculty.dto.ApiModels.Student;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// Ovdje učitavam detalj studentskog naloga i obrađujem radnje s tog ekrana.
@WebServlet("/students/view")
public class StudentDetailServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        try {
            Student student = Support.api(getServletContext()).student(request.getSession(), id(request));
            request.setAttribute("student", student);
            request.setAttribute("notice", notice(request.getParameter("notice")));
            Support.view(request, response, "student-detail");
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 404) response.sendError(404);
            else StudentsServlet.handleBackend(request, response, exception);
        } catch (IllegalArgumentException exception) {
            response.sendError(400);
        } catch (Exception exception) {
            response.sendError(503, "Backend trenutno nije dostupan.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        if (!Support.valid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        long studentId;
        try {
            studentId = id(request);
            String action = request.getParameter("action");
            if ("activate".equals(action) || "deactivate".equals(action)) {
                Support.api(getServletContext()).activateStudent(
                        request.getSession(), studentId, "activate".equals(action));
                response.sendRedirect(request.getContextPath() + "/students/view?id=" + studentId
                        + "&notice=activation");
            } else if ("delete".equals(action)) {
                Support.api(getServletContext()).deleteStudent(request.getSession(), studentId);
                response.sendRedirect(request.getContextPath() + "/students?notice=deleted");
            } else {
                response.sendError(400);
            }
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 409) {
                try {
                    request.setAttribute("student", Support.api(getServletContext()).student(
                            request.getSession(), id(request)));
                    request.setAttribute("error", exception.getMessage());
                    Support.view(request, response, "student-detail");
                } catch (Exception loadException) {
                    response.sendError(503, "Backend trenutno nije dostupan.");
                }
            } else if (exception.getStatusCode() == 404) {
                response.sendError(404);
            } else {
                StudentsServlet.handleBackend(request, response, exception);
            }
        } catch (IllegalArgumentException exception) {
            response.sendError(400);
        } catch (Exception exception) {
            response.sendError(503, "Backend trenutno nije dostupan.");
        }
    }

    private long id(HttpServletRequest request) {
        long value = Long.parseLong(request.getParameter("id"));
        if (value < 1) throw new IllegalArgumentException();
        return value;
    }

    private String notice(String value) {
        if ("created".equals(value)) return "Student je kreiran.";
        if ("updated".equals(value)) return "Podaci studenta su izmijenjeni.";
        if ("activation".equals(value)) return "Aktivnost naloga je izmijenjena.";
        return null;
    }
}
