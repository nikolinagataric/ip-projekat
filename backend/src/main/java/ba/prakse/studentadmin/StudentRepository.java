package ba.prakse.studentadmin;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

// Ovdje su SQL upiti za studentske profile, naloge i provjeru duplikata.
@Repository
class StudentRepository {
    private final JdbcClient jdbc;

    StudentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<StudentSummary> findPage(String query, Boolean active, int limit, long offset) {
        return jdbc.sql("""
                SELECT s.student_id, a.username, s.index_number, s.first_name, s.last_name, s.email, a.is_active
                FROM student s
                JOIN account a ON a.account_id = s.account_id
                WHERE a.role = 'STUDENT'
                  AND (:filterActive = false OR a.is_active = :active)
                  AND (:hasQuery = false
                       OR s.index_number LIKE :pattern ESCAPE '!'
                       OR s.first_name LIKE :pattern ESCAPE '!'
                       OR s.last_name LIKE :pattern ESCAPE '!'
                       OR CONCAT(s.first_name, ' ', s.last_name) LIKE :pattern ESCAPE '!'
                       OR a.username LIKE :pattern ESCAPE '!')
                ORDER BY s.last_name, s.first_name, s.student_id
                LIMIT :limit OFFSET :offset
                """)
                .param("filterActive", active != null)
                .param("active", active != null && active)
                .param("hasQuery", query != null)
                .param("pattern", query == null ? "" : "%" + escapeLike(query) + "%")
                .param("limit", limit)
                .param("offset", offset)
                .query(this::mapSummary)
                .list();
    }

    long count(String query, Boolean active) {
        return jdbc.sql("""
                SELECT COUNT(*)
                FROM student s
                JOIN account a ON a.account_id = s.account_id
                WHERE a.role = 'STUDENT'
                  AND (:filterActive = false OR a.is_active = :active)
                  AND (:hasQuery = false
                       OR s.index_number LIKE :pattern ESCAPE '!'
                       OR s.first_name LIKE :pattern ESCAPE '!'
                       OR s.last_name LIKE :pattern ESCAPE '!'
                       OR CONCAT(s.first_name, ' ', s.last_name) LIKE :pattern ESCAPE '!'
                       OR a.username LIKE :pattern ESCAPE '!')
                """)
                .param("filterActive", active != null)
                .param("active", active != null && active)
                .param("hasQuery", query != null)
                .param("pattern", query == null ? "" : "%" + escapeLike(query) + "%")
                .query(Long.class)
                .single();
    }

    Optional<StudentDetails> findById(long studentId) {
        return jdbc.sql("""
                SELECT s.student_id, s.account_id, a.username, s.index_number, s.first_name, s.last_name,
                       s.email, s.phone_number, s.address, s.date_of_birth, a.is_active, s.photo_path
                FROM student s
                JOIN account a ON a.account_id = s.account_id
                WHERE s.student_id = :studentId AND a.role = 'STUDENT'
                """)
                .param("studentId", studentId)
                .query(this::mapDetails)
                .optional();
    }

    Optional<StudentDetails> lockById(long studentId) {
        return jdbc.sql("""
                SELECT s.student_id, s.account_id, a.username, s.index_number, s.first_name, s.last_name,
                       s.email, s.phone_number, s.address, s.date_of_birth, a.is_active, s.photo_path
                FROM student s
                JOIN account a ON a.account_id = s.account_id
                WHERE s.student_id = :studentId AND a.role = 'STUDENT'
                FOR UPDATE
                """)
                .param("studentId", studentId)
                .query(this::mapDetails)
                .optional();
    }

    String conflict(String username, String indexNumber, String email, Long excludedStudentId) {
        String conflict = jdbc.sql("""
                SELECT CASE
                         WHEN EXISTS (
                           SELECT 1 FROM account a
                           WHERE LOWER(a.username) = LOWER(:username)
                             AND (:exclude = false OR a.account_id <> (
                               SELECT own.account_id FROM student own WHERE own.student_id = :studentId
                             ))
                         ) THEN 'username'
                         WHEN EXISTS (
                           SELECT 1 FROM student s
                           WHERE LOWER(s.index_number) = LOWER(:indexNumber)
                             AND (:exclude = false OR s.student_id <> :studentId)
                         ) THEN 'indexNumber'
                         WHEN EXISTS (
                           SELECT 1 FROM student s
                           WHERE LOWER(s.email) = LOWER(:email)
                             AND (:exclude = false OR s.student_id <> :studentId)
                         ) THEN 'email'
                         ELSE 'none'
                       END
                """)
                .param("username", username)
                .param("indexNumber", indexNumber)
                .param("email", email)
                .param("exclude", excludedStudentId != null)
                .param("studentId", excludedStudentId == null ? 0L : excludedStudentId)
                .query(String.class)
                .single();
        return "none".equals(conflict) ? null : conflict;
    }

    long createAccount(StudentDraft student, String passwordHash, LocalDateTime createdAt) {
        jdbc.sql("""
                INSERT INTO account (username, password_hash, role, is_active, created_at)
                VALUES (:username, :passwordHash, 'STUDENT', :active, :createdAt)
                """)
                .param("username", student.username())
                .param("passwordHash", passwordHash)
                .param("active", student.active())
                .param("createdAt", createdAt)
                .update();
        return jdbc.sql("SELECT account_id FROM account WHERE username = :username")
                .param("username", student.username())
                .query(Long.class)
                .single();
    }

    long createStudent(long accountId, StudentDraft student) {
        jdbc.sql("""
                INSERT INTO student
                    (account_id, index_number, first_name, last_name, email, phone_number, address, date_of_birth)
                VALUES
                    (:accountId, :indexNumber, :firstName, :lastName, :email, :phoneNumber, :address, :dateOfBirth)
                """)
                .param("accountId", accountId)
                .param("indexNumber", student.indexNumber())
                .param("firstName", student.firstName())
                .param("lastName", student.lastName())
                .param("email", student.email())
                .param("phoneNumber", student.phoneNumber())
                .param("address", student.address())
                .param("dateOfBirth", student.dateOfBirth())
                .update();
        return jdbc.sql("SELECT student_id FROM student WHERE account_id = :accountId")
                .param("accountId", accountId)
                .query(Long.class)
                .single();
    }

    int update(long studentId, StudentDraft student) {
        return jdbc.sql("""
                UPDATE student
                SET index_number = :indexNumber,
                    first_name = :firstName,
                    last_name = :lastName,
                    email = :email,
                    phone_number = :phoneNumber,
                    address = :address,
                    date_of_birth = :dateOfBirth
                WHERE student_id = :studentId
                """)
                .param("studentId", studentId)
                .param("indexNumber", student.indexNumber())
                .param("firstName", student.firstName())
                .param("lastName", student.lastName())
                .param("email", student.email())
                .param("phoneNumber", student.phoneNumber())
                .param("address", student.address())
                .param("dateOfBirth", student.dateOfBirth())
                .update();
    }

    int updateActivation(long studentId, boolean active) {
        return jdbc.sql("""
                UPDATE account a
                JOIN student s ON s.account_id = a.account_id
                SET a.is_active = :active
                WHERE s.student_id = :studentId AND a.role = 'STUDENT'
                """)
                .param("studentId", studentId)
                .param("active", active)
                .update();
    }

    boolean hasApplications(long studentId) {
        return jdbc.sql("SELECT EXISTS(SELECT 1 FROM internship_application WHERE student_id = :studentId)")
                .param("studentId", studentId)
                .query(Boolean.class)
                .single();
    }

    void delete(long studentId, long accountId) {
        for (String table : List.of("student_qualification", "student_experience", "student_skill", "student_interest")) {
            jdbc.sql("DELETE FROM " + table + " WHERE student_id = :studentId")
                    .param("studentId", studentId)
                    .update();
        }
        jdbc.sql("DELETE FROM student WHERE student_id = :studentId")
                .param("studentId", studentId)
                .update();
        jdbc.sql("DELETE FROM account WHERE account_id = :accountId AND role = 'STUDENT'")
                .param("accountId", accountId)
                .update();
    }

    String photoPath(long studentId) {
        return jdbc.sql("SELECT photo_path FROM student WHERE student_id = :studentId")
                .param("studentId", studentId)
                .query(String.class)
                .optional()
                .orElse(null);
    }

    private StudentSummary mapSummary(ResultSet resultSet, int rowNumber) throws SQLException {
        return new StudentSummary(resultSet.getLong(1), resultSet.getString(2), resultSet.getString(3),
                resultSet.getString(4), resultSet.getString(5), resultSet.getString(6), resultSet.getBoolean(7));
    }

    private StudentDetails mapDetails(ResultSet resultSet, int rowNumber) throws SQLException {
        return new StudentDetails(resultSet.getLong(1), resultSet.getLong(2), resultSet.getString(3),
                resultSet.getString(4), resultSet.getString(5), resultSet.getString(6), resultSet.getString(7),
                resultSet.getString(8), resultSet.getString(9), resultSet.getObject(10, java.time.LocalDate.class),
                resultSet.getBoolean(11), resultSet.getString(12) != null);
    }

    private String escapeLike(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
