package ba.prakse.evaluation;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

// Ovdje su SQL upiti koji povezuju realizaciju i procjene kompanije i fakulteta.
@Repository
class EvaluationRepository {
    private final JdbcClient jdbc;

    EvaluationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<EvaluationPlacement> placement(long accountId, long placementId, String role) {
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
                WHERE p.placement_id = :placementId
                  AND
                """ + ownerCondition(role))
                .param("placementId", placementId)
                .param("accountId", accountId)
                .query((resultSet, rowNumber) -> new EvaluationPlacement(
                        resultSet.getLong(1),
                        resultSet.getString(2),
                        resultSet.getString(3),
                        resultSet.getString(4),
                        resultSet.getObject(5, LocalDate.class),
                        resultSet.getObject(6, LocalDate.class)))
                .optional();
    }

    EvaluationOverview overview(EvaluationPlacement placement) {
        return jdbc.sql("""
                SELECT ce.grade,
                       ce.comment,
                       ce.created_at,
                       ce.updated_at,
                       fe.grade,
                       fe.comment,
                       fe.created_at,
                       fe.updated_at
                FROM placement p
                LEFT JOIN company_evaluation ce ON ce.placement_id = p.placement_id
                LEFT JOIN faculty_evaluation fe ON fe.placement_id = p.placement_id
                WHERE p.placement_id = :placementId
                """)
                .param("placementId", placement.placementId())
                .query((resultSet, rowNumber) -> new EvaluationOverview(
                        placement.placementId(),
                        placement.studentName(),
                        placement.companyName(),
                        placement.internshipTitle(),
                        placement.periodStartDate(),
                        placement.periodEndDate(),
                        entry(resultSet.getObject(1, Integer.class), resultSet.getString(2),
                                resultSet.getTimestamp(3), resultSet.getTimestamp(4)),
                        entry(resultSet.getObject(5, Integer.class), resultSet.getString(6),
                                resultSet.getTimestamp(7), resultSet.getTimestamp(8))))
                .single();
    }

    void saveCompany(long placementId, int grade, String comment, LocalDateTime now) {
        jdbc.sql("""
                INSERT INTO company_evaluation (placement_id, grade, comment, created_at, updated_at)
                VALUES (:placementId, :grade, :comment, :now, :now)
                ON DUPLICATE KEY UPDATE
                    grade = VALUES(grade),
                    comment = VALUES(comment),
                    updated_at = VALUES(updated_at)
                """)
                .param("placementId", placementId)
                .param("grade", grade)
                .param("comment", comment)
                .param("now", now)
                .update();
    }

    void saveFaculty(long placementId, int grade, String comment, LocalDateTime now) {
        jdbc.sql("""
                INSERT INTO faculty_evaluation (placement_id, grade, comment, created_at, updated_at)
                VALUES (:placementId, :grade, :comment, :now, :now)
                ON DUPLICATE KEY UPDATE
                    grade = VALUES(grade),
                    comment = VALUES(comment),
                    updated_at = VALUES(updated_at)
                """)
                .param("placementId", placementId)
                .param("grade", grade)
                .param("comment", comment)
                .param("now", now)
                .update();
    }

    private EvaluationEntry entry(Integer grade, String comment, Timestamp createdAt, Timestamp updatedAt) {
        if (grade == null) {
            return null;
        }
        return new EvaluationEntry(grade, comment, createdAt.toLocalDateTime(), updatedAt.toLocalDateTime());
    }

    private String ownerCondition(String role) {
        return switch (role) {
            case "STUDENT" -> "s.account_id = :accountId";
            case "COMPANY" -> "c.account_id = :accountId";
            case "FACULTY" -> ":accountId = :accountId";
            default -> "1 = 0 AND :accountId = :accountId";
        };
    }
}
