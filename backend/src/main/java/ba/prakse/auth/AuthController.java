package ba.prakse.auth;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Ovdje klijenti čitaju CSRF token i podatke o trenutno prijavljenom korisniku.
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthResponseService authResponseService;

    public AuthController(AuthResponseService authResponseService) {
        this.authResponseService = authResponseService;
    }

    @GetMapping("/csrf")
    public ResponseEntity<CsrfResponse> csrf(HttpServletRequest request) {
        Object attribute = request.getAttribute(CsrfToken.class.getName());
        if (!(attribute instanceof CsrfToken)) {
            attribute = request.getAttribute("_csrf");
        }
        if (!(attribute instanceof CsrfToken csrfToken)) {
            throw new IllegalStateException("CSRF token is unavailable");
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new CsrfResponse(
                        csrfToken.getToken(),
                        csrfToken.getHeaderName(),
                        csrfToken.getParameterName()
                ));
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponse> me(Authentication authentication) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(authResponseService.from(authentication));
    }
}
