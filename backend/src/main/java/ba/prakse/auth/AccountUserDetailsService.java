package ba.prakse.auth;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

// Ovdje za Spring Security učitavam nalog iz baze prema korisničkom imenu.
public class AccountUserDetailsService implements UserDetailsService {

    private final JdbcClient jdbcClient;

    public AccountUserDetailsService(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        return jdbcClient.sql("""
                        SELECT account_id, username, password_hash, role, is_active
                        FROM account
                        WHERE username = :username
                        """)
                .param("username", username)
                .query((resultSet, rowNumber) -> new AccountPrincipal(
                        resultSet.getLong("account_id"),
                        resultSet.getString("username"),
                        resultSet.getString("password_hash"),
                        AccountRole.valueOf(resultSet.getString("role")),
                        resultSet.getBoolean("is_active")
                ))
                .optional()
                .orElseThrow(() -> new UsernameNotFoundException("Authentication failed"));
    }
}
