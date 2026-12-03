package ba.prakse.weeklylog;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

// Ovdje su SQL upiti za realizacije i zapise dnevnika, uz ograničenja pristupa po ulozi.
@Repository
class WeeklyLogRepository {
    private final JdbcClient jdbc;

    WeeklyLogRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<PlacementSummary> placement(long accountId, long placementId, String role) {
        String owner = ownerCondition(role);
        return jdbc.sql("""
                SELECT p.placement_id,
                       CONCAT(s.first_name, ' ', s.last_name) AS student_name,
                       c.company_name,
                       i.title,
                       i.period_start_date,
                       i.period_end_date
                FROM placement p
                JOIN internship_application ia ON ia.internship_application_id = p.internship_application_id
                JOIN student s ON s.student_id = ia.student_id
                JOIN internship i ON i.internship_id = ia.internship_id
                JOIN company c ON c.company_id = i.company_id
                WHERE p.placement_id = :id
                  AND
                """ + owner)
                .param("id", placementId)
                .param("accountId", accountId)
                .query((rs, rowNum) -> new PlacementSummary(
                        rs.getLong(1),
                        rs.getString(2),
                        rs.getString(3),
                        rs.getString(4),
                        rs.getObject(5, LocalDate.class),
                        rs.getObject(6, LocalDate.class)))
                .optional();
    }

    List<PlacementSummary> placements(long accountId, String role, String query, int limit, long offset) {
        String owner = ownerCondition(role);
        return jdbc.sql("""
                SELECT p.placement_id,
                       CONCAT(s.first_name, ' ', s.last_name),
                       c.company_name,
                       i.title,
                       i.period_start_date,
                       i.period_end_date
                FROM placement p
                JOIN internship_application ia ON ia.internship_application_id = p.internship_application_id
                JOIN student s ON s.student_id = ia.student_id
                JOIN internship i ON i.internship_id = ia.internship_id
                JOIN company c ON c.company_id = i.company_id
                WHERE
                """ + owner + """
                """ + searchCondition(role) + """
                ORDER BY p.created_at DESC, p.placement_id DESC
                LIMIT :limit OFFSET :offset
                """)
                .param("accountId", accountId)
                .param("hasQuery", !query.isBlank())
                .param("pattern", "%" + escapeLike(query) + "%")
                .param("limit", limit)
                .param("offset", offset)
                .query((rs, rowNum) -> new PlacementSummary(
                        rs.getLong(1),
                        rs.getString(2),
                        rs.getString(3),
                        rs.getString(4),
                        rs.getObject(5, LocalDate.class),
                        rs.getObject(6, LocalDate.class)))
                .list();
    }

    long countPlacements(long accountId, String role, String query) {
        String owner = ownerCondition(role);
        return jdbc.sql("""
                SELECT COUNT(*)
                FROM placement p
                JOIN internship_application ia ON ia.internship_application_id = p.internship_application_id
                JOIN student s ON s.student_id = ia.student_id
                JOIN internship i ON i.internship_id = ia.internship_id
                JOIN company c ON c.company_id = i.company_id
                WHERE
                """ + owner + """
                """ + searchCondition(role))
                .param("accountId", accountId)
                .param("hasQuery", !query.isBlank())
                .param("pattern", "%" + escapeLike(query) + "%")
                .query(Long.class)
                .single();
    }

    private String searchCondition(String role) {
        String secondColumn = role.equals("STUDENT") ? "c.company_name" : "CONCAT(s.first_name, ' ', s.last_name)";
        return """
                  AND (:hasQuery = false OR i.title LIKE :pattern ESCAPE '!'
                       OR %s LIKE :pattern ESCAPE '!')
                """.formatted(secondColumn);
    }

    List<WeeklyLogSummary> logs(long placementId) {
        return jdbc.sql("""
                SELECT weekly_log_id, week_start_date, activities, learnings, obstacles, created_at, updated_at
                FROM weekly_log
                WHERE placement_id = :id
                ORDER BY week_start_date
                """)
                .param("id", placementId)
                .query((rs, rowNum) -> new WeeklyLogSummary(
                        rs.getLong(1),
                        rs.getObject(2, LocalDate.class),
                        rs.getString(3),
                        rs.getString(4),
                        rs.getString(5),
                        rs.getObject(6, LocalDateTime.class),
                        rs.getObject(7, LocalDateTime.class)))
                .list();
    }

    void create(long placementId, WeeklyLogRequest request, LocalDateTime now) {
        jdbc.sql("""
                INSERT INTO weekly_log (
                    placement_id, week_start_date, activities, learnings, obstacles, created_at, updated_at
                ) VALUES (:placementId, :weekStartDate, :activities, :learnings, :obstacles, :now, :now)
                """)
                .param("placementId", placementId)
                .param("weekStartDate", request.weekStartDate())
                .param("activities", request.activities())
                .param("learnings", request.learnings())
                .param("obstacles", request.obstacles())
                .param("now", now)
                .update();
    }
    int update(long accountId, long logId, WeeklyLogUpdateRequest request, LocalDateTime now) {
        return jdbc.sql("""
                UPDATE weekly_log wl
                JOIN placement p ON p.placement_id = wl.placement_id
                JOIN internship_application ia ON ia.internship_application_id = p.internship_application_id
                JOIN student s ON s.student_id = ia.student_id
                SET wl.activities = :activities,
                    wl.learnings = :learnings,
                    wl.obstacles = :obstacles,
                    wl.updated_at = :now
                WHERE wl.weekly_log_id = :id
                  AND s.account_id = :accountId
                """)
                .param("id", logId)
                .param("accountId", accountId)
                .param("activities", request.activities())
                .param("learnings", request.learnings())
                .param("obstacles", request.obstacles())
                .param("now", now)
                .update();
    }

    private String escapeLike(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    private String ownerCondition(String role) {
        return switch (role) {
            case "STUDENT" -> "s.account_id = :accountId";
            case "COMPANY" -> "c.account_id = :accountId";
            case "FACULTY" -> "1 = 1";
            default -> "1 = 0";
        };
    }
}
