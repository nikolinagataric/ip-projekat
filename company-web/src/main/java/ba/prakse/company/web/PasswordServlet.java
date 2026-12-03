package ba.prakse.company.web;

import ba.prakse.company.api.BackendException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

// Ovdje obrađujem formu promjene lozinke i nakon uspjeha vraćam korisnika na prijavu.
@WebServlet("/password")
public class PasswordServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        Support.view(request, response, "password");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        if (!Support.valid(request)) { response.sendError(403); return; }
        String current = request.getParameter("currentPassword");
        String next = request.getParameter("newPassword");
        String confirmation = request.getParameter("confirmation");
        if (current == null || next == null || !next.equals(confirmation) || next.isBlank()
                || next.length() < 8 || next.getBytes(StandardCharsets.UTF_8).length > 72) {
            request.setAttribute("error", "Provjerite novu lozinku i potvrdu. Lozinka mora imati najmanje 8 znakova i najviše 72 UTF-8 bajta.");
            Support.view(request, response, "password");
            return;
        }
        try {
            Support.api(getServletContext()).changePassword(request.getSession(), current, next);
            request.getSession().invalidate();
            response.sendRedirect(request.getContextPath() + "/login?notice=password-changed");
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 400) {
                request.setAttribute("error", exception.getMessage());
                Support.view(request, response, "password");
            } else if (exception.getStatusCode() == 401 || exception.getStatusCode() == 403) {
                request.getSession().invalidate();
                response.sendRedirect(request.getContextPath() + "/login?notice=expired");
            } else response.sendError(503);
        } catch (Exception exception) {
            response.sendError(503);
        }
    }
}
