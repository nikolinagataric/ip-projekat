package ba.prakse.company.web;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// Ovdje završavam lokalnu i backend sesiju prilikom odjave kompanije.
@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!Support.valid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        boolean backendLoggedOut = true;
        try {
            Support.api(getServletContext()).logout(request.getSession());
        } catch (Exception exception) {
            backendLoggedOut = false;
        }
        request.getSession().invalidate();
        response.sendRedirect(request.getContextPath() + "/login?notice="
                + (backendLoggedOut ? "logout" : "logout-unavailable"));
    }
}
