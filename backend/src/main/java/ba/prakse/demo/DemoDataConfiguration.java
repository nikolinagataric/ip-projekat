package ba.prakse.demo;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

// Odavde učitavam osnovne fikcionalne naloge kada je izričito uključen demo režim.
@Configuration(proxyBeanMethods = false)
@Profile("demo")
@ConditionalOnProperty(prefix = "app.demo", name = "seed-enabled", havingValue = "true")
public class DemoDataConfiguration {

    private static final List<DemoAccount> DEMO_ACCOUNTS = List.of(
            new DemoAccount("fakultet", "fakultet123", "FACULTY", true),
            new DemoAccount("kompanija", "kompanija123", "COMPANY", true),
            new DemoAccount("demo.company.beta", "CompanyBetaDemo!2026", "COMPANY", true),
            new DemoAccount("student", "student123", "STUDENT", true),
            new DemoAccount("demo.inactive", "InactiveDemo!2026", "STUDENT", false)
    );

    @Bean
    ApplicationRunner demoDataInitializer(
            JdbcClient jdbcClient,
            TransactionTemplate transactionTemplate,
            PasswordEncoder passwordEncoder
    ) {
        return arguments -> transactionTemplate.executeWithoutResult(status -> {
            int existingCount = jdbcClient.sql("""
                            SELECT COUNT(*)
                            FROM account
                            WHERE username IN ('fakultet', 'kompanija', 'demo.company.beta', 'student', 'demo.inactive')
                            """)
                    .query(Integer.class)
                    .single();

            if (existingCount == 0) {
                seed(jdbcClient, passwordEncoder);
                return;
            }

            if (existingCount != DEMO_ACCOUNTS.size()) {
                throw new IllegalStateException("Demo account set is incomplete.");
            }

            verify(jdbcClient);
        });
    }

    private void seed(JdbcClient jdbcClient, PasswordEncoder passwordEncoder) {
        LocalDateTime createdAt = LocalDateTime.now(ZoneOffset.UTC);
        for (DemoAccount account : DEMO_ACCOUNTS) {
            jdbcClient.sql("""
                            INSERT INTO account (username, password_hash, role, is_active, created_at)
                            VALUES (:username, :passwordHash, :role, :active, :createdAt)
                            """)
                    .param("username", account.username())
                    .param("passwordHash", passwordEncoder.encode(account.password()))
                    .param("role", account.role())
                    .param("active", account.active())
                    .param("createdAt", createdAt)
                    .update();
        }

        jdbcClient.sql("""
                        INSERT INTO company (account_id, company_name)
                        SELECT account_id, 'Fictional Alpha Company'
                        FROM account
                        WHERE username = 'kompanija'
                        """)
                .update();
        jdbcClient.sql("""
                        INSERT INTO company (account_id, company_name)
                        SELECT account_id, 'Fictional Beta Company'
                        FROM account
                        WHERE username = 'demo.company.beta'
                        """)
                .update();
        jdbcClient.sql("""
                        INSERT INTO student (account_id, index_number, first_name, last_name, email)
                        SELECT account_id, 'DEMO-1001', 'Demo', 'Student', 'student@example.test'
                        FROM account
                        WHERE username = 'student'
                        """)
                .update();
    }

    private void verify(JdbcClient jdbcClient) {
        for (DemoAccount expected : DEMO_ACCOUNTS) {
            ExistingAccount actual = jdbcClient.sql("""
                            SELECT role
                            FROM account
                            WHERE username = :username
                            """)
                    .param("username", expected.username())
                    .query((resultSet, rowNumber) -> new ExistingAccount(
                            resultSet.getString("role")
                    ))
                    .single();

            if (!expected.role().equals(actual.role())) {
                throw new IllegalStateException("Demo account role does not match the expected local seed.");
            }
        }

        int companyProfiles = jdbcClient.sql("""
                        SELECT COUNT(*)
                        FROM company c
                        JOIN account a ON a.account_id = c.account_id
                        WHERE a.username IN ('kompanija', 'demo.company.beta')
                        """)
                .query(Integer.class)
                .single();
        int studentProfiles = jdbcClient.sql("""
                        SELECT COUNT(*)
                        FROM student s
                        JOIN account a ON a.account_id = s.account_id
                        WHERE a.username = 'student'
                        """)
                .query(Integer.class)
                .single();
        if (companyProfiles != 2 || studentProfiles != 1) {
            throw new IllegalStateException("Demo profiles do not match the expected local seed.");
        }
    }

    private record DemoAccount(String username, String password, String role, boolean active) {
    }

    private record ExistingAccount(String role) {
    }
}
