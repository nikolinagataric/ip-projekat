package ba.prakse.faculty.web;

import ba.prakse.faculty.api.BackendException;
import ba.prakse.faculty.dto.ApiModels.Me;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

// Ovdje prikazujem prijavu fakulteta i otvaram lokalnu sesiju nakon prijave na backend.
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, jakarta.servlet.ServletException {
        String notice = request.getParameter("notice");
        request.setAttribute(
                "notice",
                "expired".equals(notice)
                        ? "Sesija je istekla."
                        : "logout".equals(notice)
                                ? "Odjava je uspješna."
                                : "logout-unavailable".equals(notice)
                                        ? "Lokalna odjava je uspješna, ali backend nije potvrdio odjavu."
                                        : null
        );
        Support.view(request, response, "login");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, jakarta.servlet.ServletException {
        if (!Support.valid(request)) {
            response.sendError(403);
            return;
        }

        String username = request.getParameter("username") == null
                ? ""
                : request.getParameter("username").trim();
        String password = request.getParameter("password");
        if (username.isBlank()
                || username.length() > 100
                || password == null
                || password.isBlank()
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            error(request, response, username, "Neispravni podaci prijave.");
            return;
        }

        try {
            Me user = Support.api(getServletContext()).login(request.getSession(), username, password);
            if (!"FACULTY".equals(user.getRole())) {
                try {
                    Support.api(getServletContext()).logout(request.getSession());
                } catch (Exception ignored) {
                }
                error(request, response, username, "Ovaj portal je dostupan samo fakultetu.");
                return;
            }

            request.changeSessionId();
            request.getSession().setAttribute("user", user);
            request.getSession().removeAttribute("csrf");
            Support.csrf(request.getSession());
            response.sendRedirect(request.getContextPath() + "/companies");
        } catch (BackendException exception) {
            error(
                    request,
                    response,
                    username,
                    exception.getStatusCode() == 401
                            ? "Neispravno korisničko ime ili lozinka."
                            : "Backend trenutno nije dostupan."
            );
        } catch (Exception exception) {
            error(request, response, username, "Backend trenutno nije dostupan.");
        }
    }

    private void error(HttpServletRequest request, HttpServletResponse response, String username, String message)
            throws IOException, jakarta.servlet.ServletException {
        request.setAttribute("username", username);
        request.setAttribute("error", message);
        Support.view(request, response, "login");
    }
}
