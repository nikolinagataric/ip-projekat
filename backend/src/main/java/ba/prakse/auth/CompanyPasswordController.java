package ba.prakse.auth;

import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// Ovdje provjeravam trenutnu lozinku kompanije i u bazu upisujem BCrypt hash nove lozinke.
@RestController
public class CompanyPasswordController {
    private final JdbcClient jdbc;
    private final PasswordEncoder encoder;

    public CompanyPasswordController(JdbcClient jdbc, PasswordEncoder encoder) {
        this.jdbc = jdbc;
        this.encoder = encoder;
    }

    @Transactional
    @PostMapping("/api/company/password")
    public ResponseEntity<?> change(@AuthenticationPrincipal AccountPrincipal principal,
            @RequestBody PasswordRequest request) {
        String current = request.currentPassword();
        String next = request.newPassword();
        if (current == null || current.isBlank() || current.getBytes(StandardCharsets.UTF_8).length > 72
                || next == null || next.isBlank() || next.length() < 8
                || next.getBytes(StandardCharsets.UTF_8).length > 72 || current.equals(next)) {
            return ResponseEntity.badRequest().body(new Error("Nova lozinka nije ispravna ili je jednaka trenutnoj."));
        }
        String hash = jdbc.sql("SELECT password_hash FROM account WHERE account_id = :id AND role = 'COMPANY' AND is_active = true FOR UPDATE")
                .param("id", principal.accountId()).query(String.class).optional().orElse(null);
        if (hash == null || !hash.equals(principal.passwordHash()) || !encoder.matches(current, hash)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new Error("Trenutna lozinka nije ispravna."));
        }
        jdbc.sql("UPDATE account SET password_hash = :hash WHERE account_id = :id")
                .param("hash", encoder.encode(next)).param("id", principal.accountId()).update();
        return ResponseEntity.noContent().build();
    }

    public record PasswordRequest(String currentPassword, String newPassword) { }
    public record Error(String error) { }
}
