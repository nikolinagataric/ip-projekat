package ba.prakse.application;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

// Ovdje su SQL upiti za prijave, odluke kompanije i nastanak realizacije.
@Repository
public class InternshipApplicationRepository {

    private final JdbcClient jdbcClient;

    public InternshipApplicationRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public Optional<Long> findStudentId(long accountId) {
        return jdbcClient.sql("""
                        SELECT s.student_id
                        FROM student s
                        JOIN account a ON a.account_id = s.account_id
                        WHERE s.account_id = :accountId
                          AND a.role = 'STUDENT'
                          AND a.is_active = true
                        """)
                .param("accountId", accountId)
                .query(Long.class)
                .optional();
    }

    public Optional<Long> lockAvailableInternship(long internshipId, LocalDate today) {
        return jdbcClient.sql("""
                        SELECT i.internship_id
                        FROM internship i
                        JOIN company c ON c.company_id = i.company_id
                        JOIN account a ON a.account_id = c.account_id
                        WHERE i.internship_id = :internshipId
                          AND i.status = 'PUBLISHED'
                          AND i.application_deadline >= :today
                          AND a.role = 'COMPANY'
                          AND a.is_active = true
                        FOR UPDATE
                        """)
                .param("internshipId", internshipId)
                .param("today", today)
                .query(Long.class)
                .optional();
    }

    public long create(long internshipId, long studentId, LocalDateTime appliedAt) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcClient.sql("""
                        INSERT INTO internship_application (
                            internship_id, student_id, status, applied_at, decision_at
                        ) VALUES (:internshipId, :studentId, 'PENDING', :appliedAt, NULL)
                        """)
                .param("internshipId", internshipId)
                .param("studentId", studentId)
                .param("appliedAt", appliedAt)
                .update(keyHolder, "internship_application_id");
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Identifikator prijave nije vraćen.");
        }
        return key.longValue();
    }

    private static final String STUDENT_FILTER = """
            WHERE s.account_id = :accountId
              AND (:hasStatus = false OR ia.status = :status)
              AND (:hasQuery = false OR i.title LIKE :pattern ESCAPE '!')
            """;

    public List<ApplicationRow> findStudentPage(long accountId, ApplicationStatus status, String query, int limit, long offset) {
        return jdbcClient.sql(baseSelect() + STUDENT_FILTER + """
                        ORDER BY ia.applied_at DESC, ia.internship_application_id DESC
                        LIMIT :limit OFFSET :offset
                        """)
                .param("accountId", accountId)
                .param("hasStatus", status != null)
                .param("status", status == null ? "" : status.name())
                .param("hasQuery", !query.isBlank())
                .param("pattern", titlePattern(query))
                .param("limit", limit)
                .param("offset", offset)
                .query(this::mapRow)
                .list();
    }

    public long countStudent(long accountId, ApplicationStatus status, String query) {
        return jdbcClient.sql("""
                        SELECT COUNT(*)
                        FROM internship_application ia
                        JOIN student s ON s.student_id = ia.student_id
                        JOIN internship i ON i.internship_id = ia.internship_id
                        """ + STUDENT_FILTER)
                .param("accountId", accountId)
                .param("hasStatus", status != null)
                .param("status", status == null ? "" : status.name())
                .param("hasQuery", !query.isBlank())
                .param("pattern", titlePattern(query))
                .query(Long.class)
                .single();
    }

    private static String titlePattern(String query) {
        return "%" + query.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    public Optional<ApplicationRow> findStudentDetail(long accountId, long applicationId) {
        return jdbcClient.sql(baseSelect() + """
                        WHERE s.account_id = :accountId
                          AND ia.internship_application_id = :applicationId
                        """)
                .param("accountId", accountId)
                .param("applicationId", applicationId)
                .query(this::mapRow)
                .optional();
    }

    public List<ApplicationRow> findCompanyPage(
            long companyId,
            Long internshipId,
            ApplicationStatus status,
            int limit,
            long offset
    ) {
        return jdbcClient.sql(baseSelect() + """
                        WHERE i.company_id = :companyId
                          AND (:hasInternship = false OR i.internship_id = :internshipId)
                          AND (:hasStatus = false OR ia.status = :status)
                        ORDER BY ia.applied_at DESC, ia.internship_application_id DESC
                        LIMIT :limit OFFSET :offset
                        """)
                .param("companyId", companyId)
                .param("hasInternship", internshipId != null)
                .param("internshipId", internshipId == null ? 0 : internshipId)
                .param("hasStatus", status != null)
                .param("status", status == null ? "" : status.name())
                .param("limit", limit)
                .param("offset", offset)
                .query(this::mapRow)
                .list();
    }

    public long countCompany(long companyId, Long internshipId, ApplicationStatus status) {
        return jdbcClient.sql("""
                        SELECT COUNT(*)
                        FROM internship_application ia
                        JOIN internship i ON i.internship_id = ia.internship_id
                        WHERE i.company_id = :companyId
                          AND (:hasInternship = false OR i.internship_id = :internshipId)
                          AND (:hasStatus = false OR ia.status = :status)
                        """)
                .param("companyId", companyId)
                .param("hasInternship", internshipId != null)
                .param("internshipId", internshipId == null ? 0 : internshipId)
                .param("hasStatus", status != null)
                .param("status", status == null ? "" : status.name())
                .query(Long.class)
                .single();
    }

    public Optional<ApplicationRow> findCompanyDetail(long companyId, long applicationId) {
        return jdbcClient.sql(baseSelect() + """
                        WHERE i.company_id = :companyId
                          AND ia.internship_application_id = :applicationId
                        """)
                .param("companyId", companyId)
                .param("applicationId", applicationId)
                .query(this::mapRow)
                .optional();
    }

    public Optional<Long> findCompanyIdByAccountId(long accountId) {
        return jdbcClient.sql("SELECT company_id FROM company WHERE account_id = :accountId")
                .param("accountId", accountId)
                .query(Long.class)
                .optional();
    }

    public Optional<Long> findCompanyInternshipId(long companyId, long applicationId) {
        return jdbcClient.sql("""
                        SELECT i.internship_id
                        FROM internship_application ia
                        JOIN internship i ON i.internship_id = ia.internship_id
                        WHERE ia.internship_application_id = :applicationId
                          AND i.company_id = :companyId
                        """)
                .param("companyId", companyId)
                .param("applicationId", applicationId)
                .query(Long.class)
                .optional();
    }

    public boolean lockCompanyInternship(long companyId, long internshipId) {
        return jdbcClient.sql("""
                        SELECT internship_id
                        FROM internship
                        WHERE internship_id = :internshipId AND company_id = :companyId
                        FOR UPDATE
                        """)
                .param("companyId", companyId)
                .param("internshipId", internshipId)
                .query(Long.class)
                .optional()
                .isPresent();
    }

    public Optional<ApplicationRow> lockCompanyApplication(long applicationId, long internshipId) {
        return jdbcClient.sql(baseSelect() + """
                        WHERE ia.internship_application_id = :applicationId
                          AND ia.internship_id = :internshipId
                        FOR UPDATE
                        """)
                .param("applicationId", applicationId)
                .param("internshipId", internshipId)
                .query(this::mapRow)
                .optional();
    }

    public void decide(long applicationId, ApplicationStatus status, LocalDateTime decisionAt) {
        jdbcClient.sql("""
                        UPDATE internship_application
                        SET status = :status, decision_at = :decisionAt
                        WHERE internship_application_id = :applicationId
                        """)
                .param("applicationId", applicationId)
                .param("status", status.name())
                .param("decisionAt", decisionAt)
                .update();
    }

    public long createPlacement(long applicationId, LocalDateTime createdAt) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcClient.sql("""
                        INSERT INTO placement (internship_application_id, created_at)
                        VALUES (:applicationId, :createdAt)
                        """)
                .param("applicationId", applicationId)
                .param("createdAt", createdAt)
                .update(keyHolder, "placement_id");
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Identifikator realizacije nije vraćen.");
        }
        return key.longValue();
    }

    private String baseSelect() {
        return """
                SELECT ia.internship_application_id, ia.internship_id, s.account_id AS student_account_id,
                       i.title AS internship_title, c.company_name, s.first_name, s.last_name, s.index_number,
                       ia.status, i.period_start_date, i.period_end_date, ia.applied_at, ia.decision_at,
                       p.placement_id, p.created_at AS placement_created_at
                FROM internship_application ia
                JOIN internship i ON i.internship_id = ia.internship_id
                JOIN company c ON c.company_id = i.company_id
                JOIN student s ON s.student_id = ia.student_id
                LEFT JOIN placement p ON p.internship_application_id = ia.internship_application_id
                """;
    }

    private ApplicationRow mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
        Long placementId = resultSet.getObject("placement_id", Long.class);
        return new ApplicationRow(
                resultSet.getLong("internship_application_id"),
                resultSet.getLong("internship_id"),
                resultSet.getLong("student_account_id"),
                resultSet.getString("internship_title"),
                resultSet.getString("company_name"),
                resultSet.getString("first_name"),
                resultSet.getString("last_name"),
                resultSet.getString("index_number"),
                resultSet.getString("status"),
                resultSet.getObject("period_start_date", LocalDate.class),
                resultSet.getObject("period_end_date", LocalDate.class),
                resultSet.getObject("applied_at", LocalDateTime.class),
                resultSet.getObject("decision_at", LocalDateTime.class),
                placementId,
                resultSet.getObject("placement_created_at", LocalDateTime.class)
        );
    }
}
