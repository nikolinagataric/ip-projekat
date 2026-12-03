package ba.prakse.company.web;

import ba.prakse.company.api.BackendException;
import ba.prakse.company.dto.ApiModels.Me;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

// Ovdje prikazujem prijavu kompanije i otvaram lokalnu sesiju poslije uspješne prijave na backend.
@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        String notice = request.getParameter("notice");
        String message = "password-changed".equals(notice) ? "Lozinka je promijenjena. Prijavite se novom lozinkom."
                : "expired".equals(notice) ? "Sesija je istekla."
                : "logout".equals(notice) ? "Odjava je uspješna."
                : "logout-unavailable".equals(notice)
                        ? "Lokalna odjava je uspješna, ali backend nije potvrdio odjavu."
                        : null;
        request.setAttribute("notice", message);
        Support.view(request, response, "login");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        if (!Support.valid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        String username = request.getParameter("username") == null ? "" : request.getParameter("username").trim();
        String password = request.getParameter("password");
        if (username.isBlank() || username.length() > 100 || password == null || password.isBlank()
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            showError(request, response, username, "Neispravni podaci prijave.");
            return;
        }

        try {
            Me user = Support.api(getServletContext()).login(request.getSession(), username, password);
            if (!"COMPANY".equals(user.getRole())) {
                try {
                    Support.api(getServletContext()).logout(request.getSession());
                } catch (Exception ignored) {
                }
                showError(request, response, username, "Ovaj portal je dostupan samo kompanijama.");
                return;
            }
            request.changeSessionId();
            request.getSession().setAttribute("user", user);
            request.getSession().removeAttribute("csrf");
            Support.csrf(request.getSession());
            response.sendRedirect(request.getContextPath() + "/internships");
        } catch (BackendException exception) {
            showError(request, response, username, exception.getStatusCode() == 401
                    ? "Neispravno korisničko ime ili lozinka."
                    : "Backend trenutno nije dostupan.");
        } catch (Exception exception) {
            showError(request, response, username, "Backend trenutno nije dostupan.");
        }
    }

    private void showError(HttpServletRequest request, HttpServletResponse response, String username, String message)
            throws IOException, ServletException {
        request.setAttribute("username", username);
        request.setAttribute("error", message);
        Support.view(request, response, "login");
    }
}
