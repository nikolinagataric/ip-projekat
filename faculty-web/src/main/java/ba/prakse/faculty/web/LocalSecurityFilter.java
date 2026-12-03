package ba.prakse.faculty.web;

import ba.prakse.faculty.api.BackendException;
import ba.prakse.faculty.dto.ApiModels.Me;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

// Ovdje provjeravam lokalnu prijavu prije otvaranja zaštićenih fakultetskih stranica.
public class LocalSecurityFilter implements Filter {

    @Override
    public void doFilter(
            ServletRequest servletRequest,
            ServletResponse servletResponse,
            FilterChain filterChain
    ) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        if (request.getServletPath().startsWith("/assets/")) {
            filterChain.doFilter(request, response);
            return;
        }

        response.setHeader("Cache-Control", "no-store");
        if ("/login".equals(request.getServletPath())) {
            request.setAttribute("csrfToken", Support.csrf(request.getSession()));
            filterChain.doFilter(request, response);
            return;
        }

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        try {
            Me user = Support.api(request.getServletContext()).me(session);
            if (!"FACULTY".equals(user.getRole())) {
                throw new BackendException(403, "Nedozvoljen pristup.");
            }
            session.setAttribute("user", user);
        } catch (BackendException exception) {
            if (exception.getStatusCode() == 401 || exception.getStatusCode() == 403) {
                session.invalidate();
                response.sendRedirect(request.getContextPath() + "/login?notice=expired");
                return;
            }
            response.sendError(503, "Backend trenutno nije dostupan.");
            return;
        } catch (Exception exception) {
            response.sendError(503, "Backend trenutno nije dostupan.");
            return;
        }

        request.setAttribute("csrfToken", Support.csrf(session));
        filterChain.doFilter(request, response);
    }
}
