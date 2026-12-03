package ba.prakse.auth;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

// Ovdje iz prijavljenog naloga pripremam podatke koje klijent prikazuje nakon prijave.
@Service
public class AuthResponseService {

    private final JdbcClient jdbcClient;

    public AuthResponseService(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public AuthResponse from(Authentication authentication) {
        AccountPrincipal principal = (AccountPrincipal) authentication.getPrincipal();
        return new AuthResponse(
                principal.accountId(),
                principal.username(),
                principal.role(),
                displayName(principal)
        );
    }

    private String displayName(AccountPrincipal principal) {
        return switch (principal.role()) {
            case STUDENT -> jdbcClient.sql("""
                            SELECT CONCAT(first_name, ' ', last_name)
                            FROM student
                            WHERE account_id = :accountId
                            """)
                    .param("accountId", principal.accountId())
                    .query(String.class)
                    .optional()
                    .orElse(principal.username());
            case COMPANY -> jdbcClient.sql("""
                            SELECT company_name
                            FROM company
                            WHERE account_id = :accountId
                            """)
                    .param("accountId", principal.accountId())
                    .query(String.class)
                    .optional()
                    .orElse(principal.username());
            case FACULTY -> "Fakultet";
        };
    }
}
