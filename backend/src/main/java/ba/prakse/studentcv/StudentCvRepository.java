package ba.prakse.studentcv;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

// Ovdje su SQL upiti za profil i stavke CV-a. Izmjene ograničavam na vlasnika CV-a.
@Repository
public class StudentCvRepository {

    private final JdbcClient jdbcClient;

    public StudentCvRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public Optional<Long> findStudentIdByAccountId(long accountId) {
        return jdbcClient.sql("SELECT student_id FROM student WHERE account_id = :accountId")
                .param("accountId", accountId)
                .query(Long.class)
                .optional();
    }

    public Optional<StudentPhotoReference> findPhotoReferenceByAccountId(long accountId) {
        return jdbcClient.sql("SELECT student_id, photo_path FROM student WHERE account_id = :accountId")
                .param("accountId", accountId)
                .query((resultSet, rowNumber) -> new StudentPhotoReference(
                        resultSet.getLong("student_id"),
                        resultSet.getString("photo_path")
                ))
                .optional();
    }

    public Optional<StudentPhotoReference> lockPhotoReferenceByAccountId(long accountId) {
        return jdbcClient.sql("SELECT student_id, photo_path FROM student WHERE account_id = :accountId FOR UPDATE")
                .param("accountId", accountId)
                .query((resultSet, rowNumber) -> new StudentPhotoReference(
                        resultSet.getLong("student_id"),
                        resultSet.getString("photo_path")
                ))
                .optional();
    }

    public int updatePhotoPath(long studentId, String photoPath) {
        return jdbcClient.sql("UPDATE student SET photo_path = :photoPath WHERE student_id = :studentId")
                .param("studentId", studentId)
                .param("photoPath", photoPath)
                .update();
    }

    public Optional<StudentProfile> findProfile(long studentId) {
        return jdbcClient.sql("""
                        SELECT index_number, first_name, last_name, email, phone_number, address, date_of_birth
                        FROM student
                        WHERE student_id = :studentId
                        """)
                .param("studentId", studentId)
                .query(this::mapProfile)
                .optional();
    }

    public List<StudentQualification> findQualifications(long studentId) {
        return jdbcClient.sql("""
                        SELECT student_qualification_id, qualification_type, institution_name, title,
                               start_date, end_date, description
                        FROM student_qualification
                        WHERE student_id = :studentId
                        ORDER BY start_date DESC, student_qualification_id DESC
                        """)
                .param("studentId", studentId)
                .query(this::mapQualification)
                .list();
    }

    public List<StudentExperience> findExperiences(long studentId) {
        return jdbcClient.sql("""
                        SELECT student_experience_id, experience_type, organization_name, position_title,
                               start_date, end_date, description
                        FROM student_experience
                        WHERE student_id = :studentId
                        ORDER BY start_date DESC, student_experience_id DESC
                        """)
                .param("studentId", studentId)
                .query(this::mapExperience)
                .list();
    }

    public List<StudentSkill> findSkills(long studentId) {
        return jdbcClient.sql("""
                        SELECT student_skill_id, skill_name, proficiency_level
                        FROM student_skill
                        WHERE student_id = :studentId
                        ORDER BY skill_name, student_skill_id
                        """)
                .param("studentId", studentId)
                .query(this::mapSkill)
                .list();
    }

    public List<StudentInterest> findInterests(long studentId) {
        return jdbcClient.sql("""
                        SELECT student_interest_id, interest_name
                        FROM student_interest
                        WHERE student_id = :studentId
                        ORDER BY interest_name, student_interest_id
                        """)
                .param("studentId", studentId)
                .query(this::mapInterest)
                .list();
    }

    public int updateProfile(long studentId, StudentProfileInput input) {
        return jdbcClient.sql("""
                        UPDATE student
                        SET first_name = :firstName,
                            last_name = :lastName,
                            email = :email,
                            phone_number = :phoneNumber,
                            address = :address,
                            date_of_birth = :dateOfBirth
                        WHERE student_id = :studentId
                        """)
                .param("studentId", studentId)
                .param("firstName", input.firstName())
                .param("lastName", input.lastName())
                .param("email", input.email())
                .param("phoneNumber", input.phoneNumber())
                .param("address", input.address())
                .param("dateOfBirth", input.dateOfBirth())
                .update();
    }

    public long createQualification(long studentId, QualificationInput input) {
        jdbcClient.sql("""
                        INSERT INTO student_qualification (
                            student_id, qualification_type, institution_name, title, start_date, end_date, description
                        ) VALUES (
                            :studentId, :qualificationType, :institutionName, :title, :startDate, :endDate, :description
                        )
                        """)
                .param("studentId", studentId)
                .param("qualificationType", input.qualificationType())
                .param("institutionName", input.institutionName())
                .param("title", input.title())
                .param("startDate", input.startDate())
                .param("endDate", input.endDate())
                .param("description", input.description())
                .update();
        return lastInsertedId();
    }

    public int updateQualification(long studentId, long qualificationId, QualificationInput input) {
        return jdbcClient.sql("""
                        UPDATE student_qualification
                        SET qualification_type = :qualificationType,
                            institution_name = :institutionName,
                            title = :title,
                            start_date = :startDate,
                            end_date = :endDate,
                            description = :description
                        WHERE student_qualification_id = :qualificationId AND student_id = :studentId
                        """)
                .param("studentId", studentId)
                .param("qualificationId", qualificationId)
                .param("qualificationType", input.qualificationType())
                .param("institutionName", input.institutionName())
                .param("title", input.title())
                .param("startDate", input.startDate())
                .param("endDate", input.endDate())
                .param("description", input.description())
                .update();
    }

    public int deleteQualification(long studentId, long qualificationId) {
        return jdbcClient.sql("""
                        DELETE FROM student_qualification
                        WHERE student_qualification_id = :qualificationId AND student_id = :studentId
                        """)
                .param("studentId", studentId)
                .param("qualificationId", qualificationId)
                .update();
    }

    public Optional<StudentQualification> findQualification(long studentId, long qualificationId) {
        return jdbcClient.sql("""
                        SELECT student_qualification_id, qualification_type, institution_name, title,
                               start_date, end_date, description
                        FROM student_qualification
                        WHERE student_qualification_id = :qualificationId AND student_id = :studentId
                        """)
                .param("studentId", studentId)
                .param("qualificationId", qualificationId)
                .query(this::mapQualification)
                .optional();
    }

    public long createExperience(long studentId, ExperienceInput input) {
        jdbcClient.sql("""
                        INSERT INTO student_experience (
                            student_id, experience_type, organization_name, position_title, start_date, end_date, description
                        ) VALUES (
                            :studentId, :experienceType, :organizationName, :positionTitle, :startDate, :endDate, :description
                        )
                        """)
                .param("studentId", studentId)
                .param("experienceType", input.experienceType())
                .param("organizationName", input.organizationName())
                .param("positionTitle", input.positionTitle())
                .param("startDate", input.startDate())
                .param("endDate", input.endDate())
                .param("description", input.description())
                .update();
        return lastInsertedId();
    }

    public int updateExperience(long studentId, long experienceId, ExperienceInput input) {
        return jdbcClient.sql("""
                        UPDATE student_experience
                        SET experience_type = :experienceType,
                            organization_name = :organizationName,
                            position_title = :positionTitle,
                            start_date = :startDate,
                            end_date = :endDate,
                            description = :description
                        WHERE student_experience_id = :experienceId AND student_id = :studentId
                        """)
                .param("studentId", studentId)
                .param("experienceId", experienceId)
                .param("experienceType", input.experienceType())
                .param("organizationName", input.organizationName())
                .param("positionTitle", input.positionTitle())
                .param("startDate", input.startDate())
                .param("endDate", input.endDate())
                .param("description", input.description())
                .update();
    }

    public int deleteExperience(long studentId, long experienceId) {
        return jdbcClient.sql("""
                        DELETE FROM student_experience
                        WHERE student_experience_id = :experienceId AND student_id = :studentId
                        """)
                .param("studentId", studentId)
                .param("experienceId", experienceId)
                .update();
    }

    public Optional<StudentExperience> findExperience(long studentId, long experienceId) {
        return jdbcClient.sql("""
                        SELECT student_experience_id, experience_type, organization_name, position_title,
                               start_date, end_date, description
                        FROM student_experience
                        WHERE student_experience_id = :experienceId AND student_id = :studentId
                        """)
                .param("studentId", studentId)
                .param("experienceId", experienceId)
                .query(this::mapExperience)
                .optional();
    }

    public long createSkill(long studentId, SkillInput input) {
        jdbcClient.sql("""
                        INSERT INTO student_skill (student_id, skill_name, proficiency_level)
                        VALUES (:studentId, :skillName, :proficiencyLevel)
                        """)
                .param("studentId", studentId)
                .param("skillName", input.skillName())
                .param("proficiencyLevel", input.proficiencyLevel())
                .update();
        return lastInsertedId();
    }

    public int updateSkill(long studentId, long skillId, SkillInput input) {
        return jdbcClient.sql("""
                        UPDATE student_skill
                        SET skill_name = :skillName, proficiency_level = :proficiencyLevel
                        WHERE student_skill_id = :skillId AND student_id = :studentId
                        """)
                .param("studentId", studentId)
                .param("skillId", skillId)
                .param("skillName", input.skillName())
                .param("proficiencyLevel", input.proficiencyLevel())
                .update();
    }

    public int deleteSkill(long studentId, long skillId) {
        return jdbcClient.sql("""
                        DELETE FROM student_skill
                        WHERE student_skill_id = :skillId AND student_id = :studentId
                        """)
                .param("studentId", studentId)
                .param("skillId", skillId)
                .update();
    }

    public Optional<StudentSkill> findSkill(long studentId, long skillId) {
        return jdbcClient.sql("""
                        SELECT student_skill_id, skill_name, proficiency_level
                        FROM student_skill
                        WHERE student_skill_id = :skillId AND student_id = :studentId
                        """)
                .param("studentId", studentId)
                .param("skillId", skillId)
                .query(this::mapSkill)
                .optional();
    }

    public long createInterest(long studentId, InterestInput input) {
        jdbcClient.sql("""
                        INSERT INTO student_interest (student_id, interest_name)
                        VALUES (:studentId, :interestName)
                        """)
                .param("studentId", studentId)
                .param("interestName", input.interestName())
                .update();
        return lastInsertedId();
    }

    public int updateInterest(long studentId, long interestId, InterestInput input) {
        return jdbcClient.sql("""
                        UPDATE student_interest
                        SET interest_name = :interestName
                        WHERE student_interest_id = :interestId AND student_id = :studentId
                        """)
                .param("studentId", studentId)
                .param("interestId", interestId)
                .param("interestName", input.interestName())
                .update();
    }

    public int deleteInterest(long studentId, long interestId) {
        return jdbcClient.sql("""
                        DELETE FROM student_interest
                        WHERE student_interest_id = :interestId AND student_id = :studentId
                        """)
                .param("studentId", studentId)
                .param("interestId", interestId)
                .update();
    }

    public Optional<StudentInterest> findInterest(long studentId, long interestId) {
        return jdbcClient.sql("""
                        SELECT student_interest_id, interest_name
                        FROM student_interest
                        WHERE student_interest_id = :interestId AND student_id = :studentId
                        """)
                .param("studentId", studentId)
                .param("interestId", interestId)
                .query(this::mapInterest)
                .optional();
    }

    private long lastInsertedId() {
        return jdbcClient.sql("SELECT LAST_INSERT_ID()")
                .query(Long.class)
                .single();
    }

    private StudentProfile mapProfile(ResultSet resultSet, int rowNumber) throws SQLException {
        return new StudentProfile(
                resultSet.getString("index_number"),
                resultSet.getString("first_name"),
                resultSet.getString("last_name"),
                resultSet.getString("email"),
                resultSet.getString("phone_number"),
                resultSet.getString("address"),
                resultSet.getObject("date_of_birth", java.time.LocalDate.class)
        );
    }

    private StudentQualification mapQualification(ResultSet resultSet, int rowNumber) throws SQLException {
        return new StudentQualification(
                resultSet.getLong("student_qualification_id"),
                resultSet.getString("qualification_type"),
                resultSet.getString("institution_name"),
                resultSet.getString("title"),
                resultSet.getObject("start_date", java.time.LocalDate.class),
                resultSet.getObject("end_date", java.time.LocalDate.class),
                resultSet.getString("description")
        );
    }

    private StudentExperience mapExperience(ResultSet resultSet, int rowNumber) throws SQLException {
        return new StudentExperience(
                resultSet.getLong("student_experience_id"),
                resultSet.getString("experience_type"),
                resultSet.getString("organization_name"),
                resultSet.getString("position_title"),
                resultSet.getObject("start_date", java.time.LocalDate.class),
                resultSet.getObject("end_date", java.time.LocalDate.class),
                resultSet.getString("description")
        );
    }

    private StudentSkill mapSkill(ResultSet resultSet, int rowNumber) throws SQLException {
        return new StudentSkill(
                resultSet.getLong("student_skill_id"),
                resultSet.getString("skill_name"),
                resultSet.getString("proficiency_level")
        );
    }

    private StudentInterest mapInterest(ResultSet resultSet, int rowNumber) throws SQLException {
        return new StudentInterest(resultSet.getLong("student_interest_id"), resultSet.getString("interest_name"));
    }
}
