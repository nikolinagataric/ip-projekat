package ba.prakse.auth;

// Ovdje vraćam CSRF token i naziv zaglavlja kroz koje ga klijent šalje.
public record CsrfResponse(
        String token,
        String headerName,
        String parameterName
) {
}
