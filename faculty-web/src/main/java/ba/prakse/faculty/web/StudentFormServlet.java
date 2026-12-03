package ba.prakse.faculty.web;

import ba.prakse.faculty.api.BackendException;
import ba.prakse.faculty.dto.ApiModels.Student;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

// Ovdje otvaram i obrađujem formu za unos ili izmjenu studentskog naloga.
@WebServlet("/students/form")
public class StudentFormServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        String id = request.getParameter("id");
        try {
            if (id != null) {
                Student student = Support.api(getServletContext()).student(request.getSession(), positive(id));
                populate(request, student);
                request.setAttribute("editing", true);
            } else {
                request.setAttribute("active", true);
            }
            Support.view(request, response, "student-form");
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
        boolean editing = request.getParameter("studentId") != null;
        Map<String, Object> body = body(request, editing);
        preserve(request, body, editing);
        String password = request.getParameter("password");
        if (!editing && (password == null || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72)) {
            show(request, response, "Lozinka mora imati najmanje 8 znakova i najviše 72 UTF-8 bajta.");
            return;
        }
        try {
            Student result;
            String notice;
            if (editing) {
                result = Support.api(getServletContext()).updateStudent(
                        request.getSession(), positive(request.getParameter("studentId")), body);
                notice = "updated";
            } else {
                body.put("password", password);
                result = Support.api(getServletContext()).createStudent(request.getSession(), body);
                notice = "created";
            }
            response.sendRedirect(request.getContextPath() + "/students/view?id=" + result.getStudentId()
                    + "&notice=" + notice);
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 400 || exception.getStatusCode() == 409) {
                show(request, response, exception.getMessage());
            } else {
                StudentsServlet.handleBackend(request, response, exception);
            }
        } catch (IllegalArgumentException exception) {
            response.sendError(400);
        } catch (Exception exception) {
            response.sendError(503, "Backend trenutno nije dostupan.");
        }
    }

    private Map<String, Object> body(HttpServletRequest request, boolean editing) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (!editing) body.put("username", text(request, "username"));
        body.put("indexNumber", text(request, "indexNumber"));
        body.put("firstName", text(request, "firstName"));
        body.put("lastName", text(request, "lastName"));
        body.put("email", text(request, "email"));
        body.put("phoneNumber", nullable(request, "phoneNumber"));
        body.put("address", nullable(request, "address"));
        body.put("dateOfBirth", nullable(request, "dateOfBirth"));
        if (!editing) body.put("active", "true".equals(request.getParameter("active")));
        return body;
    }

    private void preserve(HttpServletRequest request, Map<String, Object> body, boolean editing) {
        body.forEach(request::setAttribute);
        request.setAttribute("editing", editing);
        if (editing) request.setAttribute("studentId", request.getParameter("studentId"));
    }

    private void populate(HttpServletRequest request, Student student) {
        request.setAttribute("studentId", student.getStudentId());
        request.setAttribute("username", student.getUsername());
        request.setAttribute("indexNumber", student.getIndexNumber());
        request.setAttribute("firstName", student.getFirstName());
        request.setAttribute("lastName", student.getLastName());
        request.setAttribute("email", student.getEmail());
        request.setAttribute("phoneNumber", student.getPhoneNumber());
        request.setAttribute("address", student.getAddress());
        request.setAttribute("dateOfBirth", student.getDateOfBirth());
        request.setAttribute("active", student.isActive());
    }

    private void show(HttpServletRequest request, HttpServletResponse response, String error)
            throws IOException, ServletException {
        request.setAttribute("error", error);
        Support.view(request, response, "student-form");
    }

    private long positive(String value) {
        long id = Long.parseLong(value);
        if (id < 1) throw new IllegalArgumentException();
        return id;
    }

    private String text(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value.trim();
    }

    private String nullable(HttpServletRequest request, String name) {
        String value = text(request, name);
        return value.isEmpty() ? null : value;
    }
}
