package ba.prakse.internship;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import ba.prakse.technology.TechnologySummary;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

// Ovdje su SQL upiti za oglase i njihove tehnologije, uključujući zajednički upit za dostupne oglase.
@Repository
public class InternshipRepository {

    private final JdbcClient jdbcClient;

    public InternshipRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public Optional<Long> findCompanyIdByAccountId(long accountId) {
        return jdbcClient.sql("SELECT company_id FROM company WHERE account_id = :accountId")
                .param("accountId", accountId)
                .query(Long.class)
                .optional();
    }

    public List<InternshipSummary> findPage(long companyId, String query, int limit, long offset) {
        return jdbcClient.sql("""
                        SELECT internship_id, title, period_start_date, period_end_date,
                               application_deadline, status, created_at, updated_at
                        FROM internship
                        WHERE company_id = :companyId
                          AND (:hasQuery = false OR title LIKE :pattern ESCAPE '!')
                        ORDER BY created_at DESC, internship_id DESC
                        LIMIT :limit OFFSET :offset
                        """)
                .param("companyId", companyId)
                .param("hasQuery", query != null)
                .param("pattern", query == null ? "" : "%" + escapeLike(query) + "%")
                .param("limit", limit)
                .param("offset", offset)
                .query(this::mapSummary)
                .list();
    }

    public long count(long companyId, String query) {
        return jdbcClient.sql("""
                        SELECT COUNT(*)
                        FROM internship
                        WHERE company_id = :companyId
                          AND (:hasQuery = false OR title LIKE :pattern ESCAPE '!')
                        """)
                .param("companyId", companyId)
                .param("hasQuery", query != null)
                .param("pattern", query == null ? "" : "%" + escapeLike(query) + "%")
                .query(Long.class)
                .single();
    }

    public Optional<InternshipDetail> findOwnDetail(long companyId, long internshipId) {
        return findOwn(companyId, internshipId, false).map(this::toDetail);
    }

    public Optional<InternshipData> findOwnForUpdate(long companyId, long internshipId) {
        return findOwn(companyId, internshipId, true);
    }

    public long create(long companyId, InternshipInput input, LocalDateTime createdAt) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcClient.sql("""
                        INSERT INTO internship (
                            company_id, title, description, period_start_date, period_end_date,
                            application_deadline, requirements, restrictions, status, published_at,
                            created_at, updated_at
                        ) VALUES (
                            :companyId, :title, :description, :periodStartDate, :periodEndDate,
                            :applicationDeadline, :requirements, :restrictions, 'DRAFT', NULL,
                            :createdAt, :createdAt
                        )
                        """)
                .param("companyId", companyId)
                .param("title", input.title())
                .param("description", input.description())
                .param("periodStartDate", input.periodStartDate())
                .param("periodEndDate", input.periodEndDate())
                .param("applicationDeadline", input.applicationDeadline())
                .param("requirements", input.requirements())
                .param("restrictions", input.restrictions())
                .param("createdAt", createdAt)
                .update(keyHolder, "internship_id");

        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Identifikator oglasa nije vraćen.");
        }
        return key.longValue();
    }

    public void addTechnologies(long internshipId, Collection<Long> technologyIds) {
        for (long technologyId : technologyIds) {
            jdbcClient.sql("""
                            INSERT INTO internship_technology (internship_id, technology_id)
                            VALUES (:internshipId, :technologyId)
                            """)
                    .param("internshipId", internshipId)
                    .param("technologyId", technologyId)
                    .update();
        }
    }

    public long countExistingTechnologies(Collection<Long> technologyIds) {
        return jdbcClient.sql("SELECT COUNT(*) FROM technology WHERE technology_id IN (:technologyIds)")
                .param("technologyIds", technologyIds)
                .query(Long.class)
                .single();
    }

    public void update(long internshipId, InternshipInput input, LocalDateTime updatedAt) {
        jdbcClient.sql("""
                        UPDATE internship
                        SET title = :title,
                            description = :description,
                            period_start_date = :periodStartDate,
                            period_end_date = :periodEndDate,
                            application_deadline = :applicationDeadline,
                            requirements = :requirements,
                            restrictions = :restrictions,
                            updated_at = :updatedAt
                        WHERE internship_id = :internshipId
                        """)
                .param("internshipId", internshipId)
                .param("title", input.title())
                .param("description", input.description())
                .param("periodStartDate", input.periodStartDate())
                .param("periodEndDate", input.periodEndDate())
                .param("applicationDeadline", input.applicationDeadline())
                .param("requirements", input.requirements())
                .param("restrictions", input.restrictions())
                .param("updatedAt", updatedAt)
                .update();
    }

    public void replaceTechnologies(long internshipId, Collection<Long> technologyIds) {
        jdbcClient.sql("DELETE FROM internship_technology WHERE internship_id = :internshipId")
                .param("internshipId", internshipId)
                .update();
        addTechnologies(internshipId, technologyIds);
    }

    public void publish(long internshipId, LocalDateTime publishedAt) {
        jdbcClient.sql("""
                        UPDATE internship
                        SET status = 'PUBLISHED', published_at = :publishedAt, updated_at = :publishedAt
                        WHERE internship_id = :internshipId
                        """)
                .param("internshipId", internshipId)
                .param("publishedAt", publishedAt)
                .update();
    }

    public void close(long internshipId, LocalDateTime updatedAt) {
        jdbcClient.sql("""
                        UPDATE internship
                        SET status = 'CLOSED', updated_at = :updatedAt
                        WHERE internship_id = :internshipId
                        """)
                .param("internshipId", internshipId)
                .param("updatedAt", updatedAt)
                .update();
    }

    public boolean hasPlacement(long internshipId) {
        return jdbcClient.sql("""
                        SELECT EXISTS (
                            SELECT 1
                            FROM internship_application application
                            JOIN placement ON placement.internship_application_id = application.internship_application_id
                            WHERE application.internship_id = :internshipId
                        )
                        """)
                .param("internshipId", internshipId)
                .query(Boolean.class)
                .single();
    }

    public boolean hasApplications(long internshipId) {
        return jdbcClient.sql("SELECT EXISTS (SELECT 1 FROM internship_application WHERE internship_id = :internshipId)")
                .param("internshipId", internshipId)
                .query(Boolean.class)
                .single();
    }

    public void delete(long internshipId) {
        jdbcClient.sql("DELETE FROM internship_technology WHERE internship_id = :internshipId")
                .param("internshipId", internshipId)
                .update();
        jdbcClient.sql("DELETE FROM internship WHERE internship_id = :internshipId")
                .param("internshipId", internshipId)
                .update();
    }

    public List<TechnologySummary> findTechnologies(long internshipId) {
        return jdbcClient.sql("""
                        SELECT technology.technology_id, technology.technology_name
                        FROM internship_technology
                        JOIN technology ON technology.technology_id = internship_technology.technology_id
                        WHERE internship_technology.internship_id = :internshipId
                        ORDER BY technology.technology_name, technology.technology_id
                        """)
                .param("internshipId", internshipId)
                .query((resultSet, rowNumber) -> new TechnologySummary(
                        resultSet.getLong("technology_id"),
                        resultSet.getString("technology_name")
                ))
                .list();
    }

    public List<InternshipBrowseRow> findStudentPage(
            String query,
            Long companyId,
            Long technologyId,
            LocalDate today,
            int limit,
            long offset
    ) {
        return jdbcClient.sql("""
                        SELECT i.internship_id, i.title, c.company_id, c.company_name, i.description,
                               i.period_start_date, i.period_end_date, i.application_deadline,
                               i.requirements, i.restrictions, i.status, a.is_active AS company_active,
                               i.published_at, i.created_at, i.updated_at
                        FROM internship i
                        JOIN company c ON c.company_id = i.company_id
                        JOIN account a ON a.account_id = c.account_id
                        WHERE i.status = 'PUBLISHED'
                          AND i.application_deadline >= :today
                          AND a.role = 'COMPANY'
                          AND a.is_active = true
                          AND (:hasQuery = false OR i.title LIKE :pattern ESCAPE '!'
                               OR c.company_name LIKE :pattern ESCAPE '!')
                          AND (:hasCompany = false OR i.company_id = :companyId)
                          AND (:hasTechnology = false OR EXISTS (
                              SELECT 1
                              FROM internship_technology internshipTechnology
                              WHERE internshipTechnology.internship_id = i.internship_id
                                AND internshipTechnology.technology_id = :technologyId
                          ))
                        ORDER BY i.published_at DESC, i.internship_id DESC
                        LIMIT :limit OFFSET :offset
                        """)
                .param("today", today)
                .param("hasQuery", query != null)
                .param("pattern", query == null ? "" : "%" + escapeLike(query) + "%")
                .param("hasCompany", companyId != null)
                .param("companyId", companyId == null ? 0 : companyId)
                .param("hasTechnology", technologyId != null)
                .param("technologyId", technologyId == null ? 0 : technologyId)
                .param("limit", limit)
                .param("offset", offset)
                .query(this::mapBrowseRow)
                .list();
    }

    public long countStudentInternships(String query, Long companyId, Long technologyId, LocalDate today) {
        return jdbcClient.sql("""
                        SELECT COUNT(*)
                        FROM internship i
                        JOIN company c ON c.company_id = i.company_id
                        JOIN account a ON a.account_id = c.account_id
                        WHERE i.status = 'PUBLISHED'
                          AND i.application_deadline >= :today
                          AND a.role = 'COMPANY'
                          AND a.is_active = true
                          AND (:hasQuery = false OR i.title LIKE :pattern ESCAPE '!'
                               OR c.company_name LIKE :pattern ESCAPE '!')
                          AND (:hasCompany = false OR i.company_id = :companyId)
                          AND (:hasTechnology = false OR EXISTS (
                              SELECT 1
                              FROM internship_technology internshipTechnology
                              WHERE internshipTechnology.internship_id = i.internship_id
                                AND internshipTechnology.technology_id = :technologyId
                          ))
                        """)
                .param("today", today)
                .param("hasQuery", query != null)
                .param("pattern", query == null ? "" : "%" + escapeLike(query) + "%")
                .param("hasCompany", companyId != null)
                .param("companyId", companyId == null ? 0 : companyId)
                .param("hasTechnology", technologyId != null)
                .param("technologyId", technologyId == null ? 0 : technologyId)
                .query(Long.class)
                .single();
    }

    public Optional<InternshipBrowseRow> findStudentDetail(long internshipId, LocalDate today) {
        return jdbcClient.sql("""
                        SELECT i.internship_id, i.title, c.company_id, c.company_name, i.description,
                               i.period_start_date, i.period_end_date, i.application_deadline,
                               i.requirements, i.restrictions, i.status, a.is_active AS company_active,
                               i.published_at, i.created_at, i.updated_at
                        FROM internship i
                        JOIN company c ON c.company_id = i.company_id
                        JOIN account a ON a.account_id = c.account_id
                        WHERE i.internship_id = :internshipId
                          AND i.status = 'PUBLISHED'
                          AND i.application_deadline >= :today
                          AND a.role = 'COMPANY'
                          AND a.is_active = true
                        """)
                .param("internshipId", internshipId)
                .param("today", today)
                .query(this::mapBrowseRow)
                .optional();
    }

    public List<CompanyFilterOption> findStudentCompanies(LocalDate today) {
        return jdbcClient.sql("""
                        SELECT c.company_id, c.company_name
                        FROM company c
                        JOIN account a ON a.account_id = c.account_id
                        WHERE a.role = 'COMPANY'
                          AND a.is_active = true
                          AND EXISTS (
                              SELECT 1
                              FROM internship i
                              WHERE i.company_id = c.company_id
                                AND i.status = 'PUBLISHED'
                                AND i.application_deadline >= :today
                          )
                        ORDER BY c.company_name, c.company_id
                        """)
                .param("today", today)
                .query((resultSet, rowNumber) -> new CompanyFilterOption(
                        resultSet.getLong("company_id"),
                        resultSet.getString("company_name")
                ))
                .list();
    }

    public List<InternshipBrowseRow> findFacultyPage(
            String query,
            Long companyId,
            Long technologyId,
            InternshipStatus status,
            int limit,
            long offset
    ) {
        return jdbcClient.sql("""
                        SELECT i.internship_id, i.title, c.company_id, c.company_name, i.description,
                               i.period_start_date, i.period_end_date, i.application_deadline,
                               i.requirements, i.restrictions, i.status, a.is_active AS company_active,
                               i.published_at, i.created_at, i.updated_at
                        FROM internship i
                        JOIN company c ON c.company_id = i.company_id
                        JOIN account a ON a.account_id = c.account_id
                        WHERE (:hasQuery = false OR i.title LIKE :pattern ESCAPE '!'
                               OR c.company_name LIKE :pattern ESCAPE '!')
                          AND (:hasCompany = false OR i.company_id = :companyId)
                          AND (:hasTechnology = false OR EXISTS (
                              SELECT 1
                              FROM internship_technology internshipTechnology
                              WHERE internshipTechnology.internship_id = i.internship_id
                                AND internshipTechnology.technology_id = :technologyId
                          ))
                          AND (:hasStatus = false OR i.status = :status)
                        ORDER BY i.created_at DESC, i.internship_id DESC
                        LIMIT :limit OFFSET :offset
                        """)
                .param("hasQuery", query != null)
                .param("pattern", query == null ? "" : "%" + escapeLike(query) + "%")
                .param("hasCompany", companyId != null)
                .param("companyId", companyId == null ? 0 : companyId)
                .param("hasTechnology", technologyId != null)
                .param("technologyId", technologyId == null ? 0 : technologyId)
                .param("hasStatus", status != null)
                .param("status", status == null ? "" : status.name())
                .param("limit", limit)
                .param("offset", offset)
                .query(this::mapBrowseRow)
                .list();
    }

    public long countFacultyInternships(String query, Long companyId, Long technologyId, InternshipStatus status) {
        return jdbcClient.sql("""
                        SELECT COUNT(*)
                        FROM internship i
                        JOIN company c ON c.company_id = i.company_id
                        JOIN account a ON a.account_id = c.account_id
                        WHERE (:hasQuery = false OR i.title LIKE :pattern ESCAPE '!'
                               OR c.company_name LIKE :pattern ESCAPE '!')
                          AND (:hasCompany = false OR i.company_id = :companyId)
                          AND (:hasTechnology = false OR EXISTS (
                              SELECT 1
                              FROM internship_technology internshipTechnology
                              WHERE internshipTechnology.internship_id = i.internship_id
                                AND internshipTechnology.technology_id = :technologyId
                          ))
                          AND (:hasStatus = false OR i.status = :status)
                        """)
                .param("hasQuery", query != null)
                .param("pattern", query == null ? "" : "%" + escapeLike(query) + "%")
                .param("hasCompany", companyId != null)
                .param("companyId", companyId == null ? 0 : companyId)
                .param("hasTechnology", technologyId != null)
                .param("technologyId", technologyId == null ? 0 : technologyId)
                .param("hasStatus", status != null)
                .param("status", status == null ? "" : status.name())
                .query(Long.class)
                .single();
    }

    public Optional<InternshipBrowseRow> findFacultyDetail(long internshipId) {
        return jdbcClient.sql("""
                        SELECT i.internship_id, i.title, c.company_id, c.company_name, i.description,
                               i.period_start_date, i.period_end_date, i.application_deadline,
                               i.requirements, i.restrictions, i.status, a.is_active AS company_active,
                               i.published_at, i.created_at, i.updated_at
                        FROM internship i
                        JOIN company c ON c.company_id = i.company_id
                        JOIN account a ON a.account_id = c.account_id
                        WHERE i.internship_id = :internshipId
                        """)
                .param("internshipId", internshipId)
                .query(this::mapBrowseRow)
                .optional();
    }

    public Map<Long, List<TechnologySummary>> findTechnologiesByInternshipIds(Collection<Long> internshipIds) {
        if (internshipIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<TechnologySummary>> technologies = new LinkedHashMap<>();
        jdbcClient.sql("""
                        SELECT internship_technology.internship_id, technology.technology_id, technology.technology_name
                        FROM internship_technology
                        JOIN technology ON technology.technology_id = internship_technology.technology_id
                        WHERE internship_technology.internship_id IN (:internshipIds)
                        ORDER BY internship_technology.internship_id, technology.technology_name, technology.technology_id
                        """)
                .param("internshipIds", internshipIds)
                .query(resultSet -> {
                    long internshipId = resultSet.getLong("internship_id");
                    technologies.computeIfAbsent(internshipId, ignored -> new ArrayList<>())
                            .add(new TechnologySummary(
                                    resultSet.getLong("technology_id"),
                                    resultSet.getString("technology_name")
                            ));
                });
        return technologies;
    }

    private Optional<InternshipData> findOwn(long companyId, long internshipId, boolean lock) {
        String sql = """
                SELECT internship_id, title, description, period_start_date, period_end_date,
                       application_deadline, requirements, restrictions, status, published_at,
                       created_at, updated_at
                FROM internship
                WHERE internship_id = :internshipId AND company_id = :companyId
                """ + (lock ? " FOR UPDATE" : "");

        return jdbcClient.sql(sql)
                .param("internshipId", internshipId)
                .param("companyId", companyId)
                .query(this::mapData)
                .optional();
    }

    private InternshipSummary mapSummary(java.sql.ResultSet resultSet, int rowNumber) throws java.sql.SQLException {
        return new InternshipSummary(
                resultSet.getLong("internship_id"),
                resultSet.getString("title"),
                resultSet.getObject("period_start_date", java.time.LocalDate.class),
                resultSet.getObject("period_end_date", java.time.LocalDate.class),
                resultSet.getObject("application_deadline", java.time.LocalDate.class),
                resultSet.getString("status"),
                resultSet.getObject("created_at", LocalDateTime.class),
                resultSet.getObject("updated_at", LocalDateTime.class),
                List.of()
        );
    }

    private InternshipBrowseRow mapBrowseRow(java.sql.ResultSet resultSet, int rowNumber) throws java.sql.SQLException {
        return new InternshipBrowseRow(
                resultSet.getLong("internship_id"),
                resultSet.getString("title"),
                resultSet.getLong("company_id"),
                resultSet.getString("company_name"),
                resultSet.getString("description"),
                resultSet.getObject("period_start_date", LocalDate.class),
                resultSet.getObject("period_end_date", LocalDate.class),
                resultSet.getObject("application_deadline", LocalDate.class),
                resultSet.getString("requirements"),
                resultSet.getString("restrictions"),
                resultSet.getString("status"),
                resultSet.getBoolean("company_active"),
                resultSet.getObject("published_at", LocalDateTime.class),
                resultSet.getObject("created_at", LocalDateTime.class),
                resultSet.getObject("updated_at", LocalDateTime.class)
        );
    }

    private InternshipData mapData(java.sql.ResultSet resultSet, int rowNumber) throws java.sql.SQLException {
        return new InternshipData(
                resultSet.getLong("internship_id"),
                resultSet.getString("title"),
                resultSet.getString("description"),
                resultSet.getObject("period_start_date", java.time.LocalDate.class),
                resultSet.getObject("period_end_date", java.time.LocalDate.class),
                resultSet.getObject("application_deadline", java.time.LocalDate.class),
                resultSet.getString("requirements"),
                resultSet.getString("restrictions"),
                resultSet.getString("status"),
                resultSet.getObject("published_at", LocalDateTime.class),
                resultSet.getObject("created_at", LocalDateTime.class),
                resultSet.getObject("updated_at", LocalDateTime.class)
        );
    }

    private InternshipDetail toDetail(InternshipData data) {
        return new InternshipDetail(
                data.internshipId(),
                data.title(),
                data.description(),
                data.periodStartDate(),
                data.periodEndDate(),
                data.applicationDeadline(),
                data.requirements(),
                data.restrictions(),
                data.status(),
                data.publishedAt(),
                data.createdAt(),
                data.updatedAt(),
                findTechnologies(data.internshipId())
        );
    }

    private String escapeLike(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
