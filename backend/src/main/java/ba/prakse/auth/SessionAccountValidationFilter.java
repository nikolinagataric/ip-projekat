package ba.prakse.auth;

import java.io.IOException;
import java.time.Duration;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseCookie;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

// Ovdje provjeravam je li nalog i dalje aktivan i važi li sesija nakon promjene lozinke.
public class SessionAccountValidationFilter extends OncePerRequestFilter {

    private final JdbcClient jdbcClient;
    private final JsonApiResponseWriter responseWriter;
    private final boolean secureCookie;

    public SessionAccountValidationFilter(
            JdbcClient jdbcClient,
            JsonApiResponseWriter responseWriter,
            boolean secureCookie
    ) {
        this.jdbcClient = jdbcClient;
        this.responseWriter = responseWriter;
        this.secureCookie = secureCookie;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !path.startsWith("/api/")
                || path.equals("/api/status")
                || path.equals("/api/auth/csrf")
                || path.equals("/api/auth/login")
                || path.equals("/api/auth/logout");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof AnonymousAuthenticationToken
                || !(authentication.getPrincipal() instanceof AccountPrincipal principal)
                || !authentication.isAuthenticated()) {
            filterChain.doFilter(request, response);
            return;
        }

        boolean valid = jdbcClient.sql("""
                        SELECT username, role, is_active, password_hash
                        FROM account
                        WHERE account_id = :accountId
                        """)
                .param("accountId", principal.accountId())
                .query((resultSet, rowNumber) -> principal.username().equals(resultSet.getString("username"))
                        && principal.role().name().equals(resultSet.getString("role"))
                        && principal.passwordHash().equals(resultSet.getString("password_hash"))
                        && resultSet.getBoolean("is_active"))
                .optional()
                .orElse(false);

        if (!valid) {
            SecurityContextHolder.clearContext();
            if (request.getSession(false) != null) {
                request.getSession(false).invalidate();
            }
            response.addHeader("Set-Cookie", ResponseCookie.from("PRAKSE_API_SESSION", "")
                    .httpOnly(true)
                    .secure(secureCookie)
                    .sameSite("Lax")
                    .path("/")
                    .maxAge(Duration.ZERO)
                    .build()
                    .toString());
            responseWriter.write(response, HttpServletResponse.SC_UNAUTHORIZED,
                    new ErrorResponse("Authentication required"));
            return;
        }

        filterChain.doFilter(request, response);
    }

    public record ErrorResponse(String error) {
    }
}
