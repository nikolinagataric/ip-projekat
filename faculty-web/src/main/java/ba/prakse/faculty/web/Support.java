package ba.prakse.faculty.web;

import ba.prakse.faculty.api.BackendClient;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

// Ovdje su zajedničke pomoćne radnje za JSP prikaz, lokalni CSRF i parametre stranice.
public final class Support {

    private static final SecureRandom RANDOM = new SecureRandom();

    private Support() {
    }

    public static BackendClient api(ServletContext context) {
        return (BackendClient) context.getAttribute("api");
    }

    public static String csrf(HttpSession session) {
        String token = (String) session.getAttribute("csrf");
        if (token == null) {
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            session.setAttribute("csrf", token);
        }
        return token;
    }

    public static boolean valid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        String received = request.getParameter("csrf");
        String expected = (String) session.getAttribute("csrf");
        return received != null
                && expected != null
                && MessageDigest.isEqual(
                        received.getBytes(StandardCharsets.UTF_8),
                        expected.getBytes(StandardCharsets.UTF_8)
                );
    }

    public static void view(HttpServletRequest request, HttpServletResponse response, String view)
            throws IOException, ServletException {
        request.getRequestDispatcher("/WEB-INF/views/" + view + ".jsp").forward(request, response);
    }

    public static int page(String value) {
        try {
            return Math.max(0, Integer.parseInt(value));
        } catch (Exception ignored) {
            return 0;
        }
    }
}
