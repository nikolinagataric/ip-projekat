package ba.prakse.company;

import java.util.List;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

// Ovdje su SQL upiti nad kompanijama i njihovim nalozima.
@Repository
public class CompanyRepository {

    private final JdbcClient jdbcClient;

    public CompanyRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<CompanySummary> findPage(String query, int limit, long offset) {
        return jdbcClient.sql("""
                        SELECT c.company_id, c.company_name, a.username, a.is_active
                        FROM company c
                        JOIN account a ON a.account_id = c.account_id
                        WHERE (:hasQuery = false
                            OR c.company_name LIKE :pattern ESCAPE '!'
                            OR a.username LIKE :pattern ESCAPE '!')
                        ORDER BY c.company_name, c.company_id
                        LIMIT :limit OFFSET :offset
                        """)
                .param("hasQuery", query != null)
                .param("pattern", query == null ? "" : "%" + escapeLike(query) + "%")
                .param("limit", limit)
                .param("offset", offset)
                .query(this::mapSummary)
                .list();
    }

    public long count(String query) {
        return jdbcClient.sql("""
                        SELECT COUNT(*)
                        FROM company c
                        JOIN account a ON a.account_id = c.account_id
                        WHERE (:hasQuery = false
                            OR c.company_name LIKE :pattern ESCAPE '!'
                            OR a.username LIKE :pattern ESCAPE '!')
                        """)
                .param("hasQuery", query != null)
                .param("pattern", query == null ? "" : "%" + escapeLike(query) + "%")
                .query(Long.class)
                .single();
    }

    public Optional<CompanySummary> findById(long companyId) {
        return jdbcClient.sql("""
                        SELECT c.company_id, c.company_name, a.username, a.is_active
                        FROM company c
                        JOIN account a ON a.account_id = c.account_id
                        WHERE c.company_id = :companyId AND a.role = 'COMPANY'
                        """)
                .param("companyId", companyId)
                .query(this::mapSummary)
                .optional();
    }

    public long createAccount(String username, String passwordHash, boolean active, LocalDateTime createdAt) {
        jdbcClient.sql("""
                        INSERT INTO account (username, password_hash, role, is_active, created_at)
                        VALUES (:username, :passwordHash, 'COMPANY', :active, :createdAt)
                        """)
                .param("username", username)
                .param("passwordHash", passwordHash)
                .param("active", active)
                .param("createdAt", createdAt)
                .update();

        return jdbcClient.sql("SELECT account_id FROM account WHERE username = :username")
                .param("username", username)
                .query(Long.class)
                .single();
    }

    public long createCompany(long accountId, String companyName) {
        jdbcClient.sql("""
                        INSERT INTO company (account_id, company_name)
                        VALUES (:accountId, :companyName)
                        """)
                .param("accountId", accountId)
                .param("companyName", companyName)
                .update();

        return jdbcClient.sql("SELECT company_id FROM company WHERE account_id = :accountId")
                .param("accountId", accountId)
                .query(Long.class)
                .single();
    }

    public int updateActivation(long companyId, boolean active) {
        return jdbcClient.sql("""
                        UPDATE account a
                        JOIN company c ON c.account_id = a.account_id
                        SET a.is_active = :active
                        WHERE c.company_id = :companyId AND a.role = 'COMPANY'
                        """)
                .param("companyId", companyId)
                .param("active", active)
                .update();
    }

    private CompanySummary mapSummary(java.sql.ResultSet resultSet, int rowNumber) throws java.sql.SQLException {
        return new CompanySummary(
                resultSet.getLong("company_id"),
                resultSet.getString("company_name"),
                resultSet.getString("username"),
                resultSet.getBoolean("is_active")
        );
    }

    private String escapeLike(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
