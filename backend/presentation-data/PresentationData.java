import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** Explicit local presentation seed, outside the application source tree. */
public class PresentationData {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Path DIRECTORY = Path.of("presentation-data");
    private static final Path MANIFEST = DIRECTORY.resolve("local-manifest.json");
    private static final ZoneId SARAJEVO = ZoneId.of("Europe/Sarajevo");
    private static final Map<String, String> PRIMARY_KEYS = Map.ofEntries(
            Map.entry("account", "account_id"), Map.entry("company", "company_id"),
            Map.entry("student", "student_id"), Map.entry("student_qualification", "student_qualification_id"),
            Map.entry("student_experience", "student_experience_id"), Map.entry("student_skill", "student_skill_id"),
            Map.entry("student_interest", "student_interest_id"), Map.entry("internship", "internship_id"),
            Map.entry("internship_application", "internship_application_id"), Map.entry("placement", "placement_id"),
            Map.entry("weekly_log", "weekly_log_id"), Map.entry("company_evaluation", "company_evaluation_id"),
            Map.entry("faculty_evaluation", "faculty_evaluation_id"));

    private final Connection connection;
    private final JsonNode content;
    private final ObjectNode manifest;
    private final ObjectNode rows;
    private final LocalDate today;

    private PresentationData(Connection connection, JsonNode content, ObjectNode manifest) {
        this.connection = connection;
        this.content = content;
        this.manifest = manifest;
        this.rows = (ObjectNode) manifest.withObject("rows");
        this.today = LocalDate.parse(manifest.path("seedDate").asText());
    }

    public static void main(String[] args) {
        try {
            run(args.length == 1 && args[0].equals("--verify"));
        } catch (Exception exception) {
            String message = exception instanceof IllegalStateException ? exception.getMessage()
                    : "Ucitavanje/provjera nije zavrsena. Osjetljivi detalji nisu prikazani; postojeci podaci nisu prepisivani.";
            System.err.println(message);
            System.exit(1);
        }
    }

    private static void run(boolean verifyOnly) throws Exception {
        JsonNode content = JSON.readTree(DIRECTORY.resolve("content.json").toFile());
        require(content.path("version").asInt() == 1 && content.path("companies").size() == 6
                && content.path("students").size() == 12 && content.path("internships").size() == 24,
                "Neocekivana verzija ili obim prezentacionog sadrzaja.");
        String checksum = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(DIRECTORY.resolve("content.json"))));
        // Only DB connection properties are retained; no API keys or existing hashes are loaded.
        Properties database = new Properties();
        try (var lines = Files.lines(Path.of("application-local.properties"), StandardCharsets.UTF_8)) {
            lines.filter(line -> line.matches("\\s*DB_(URL|USERNAME|PASSWORD)\\s*=.*"))
                    .forEach(line -> {
                        int separator = line.indexOf('=');
                        database.setProperty(line.substring(0, separator).trim(), line.substring(separator + 1).trim());
                    });
        }
        for (String key : List.of("DB_URL", "DB_USERNAME", "DB_PASSWORD")) {
            String environment = System.getenv(key);
            if (environment != null) database.setProperty(key, environment);
        }
        require(database.getProperty("DB_URL", "").startsWith("jdbc:mysql:"), "Lokalna MySQL veza nije podesena.");
        try (var channel = FileChannel.open(DIRECTORY.resolve("local-manifest.lock"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                var lock = channel.tryLock()) {
            require(lock != null, "Priprema ovog skupa je vec pokrenuta.");
            try (Connection connection = DriverManager.getConnection(database.getProperty("DB_URL"),
                    database.getProperty("DB_USERNAME"), database.getProperty("DB_PASSWORD"))) {
                try (var statement = connection.createStatement()) { statement.execute("SET time_zone = '+00:00'"); }
                String identity;
                try (var statement = connection.createStatement(); var result = statement.executeQuery("SELECT DATABASE(), @@server_uuid")) {
                    result.next();
                    identity = result.getString(1) + "@" + result.getString(2);
                }
                if (Files.exists(MANIFEST)) {
                    ObjectNode manifest = (ObjectNode) JSON.readTree(MANIFEST.toFile());
                    require(identity.equals(manifest.path("databaseIdentity").asText()), "Manifest pripada drugoj bazi; ucitavanje je prekinuto.");
                    require(checksum.equals(manifest.path("contentChecksum").asText()), "Sadrzaj je promijenjen u odnosu na manifest; postojeci skup nije prepisan.");
                    var seed = new PresentationData(connection, content, manifest);
                    seed.verifyOwnedRows();
                    if (!manifest.path("state").asText().equals("ready")) {
                        manifest.put("state", "ready");
                        writeManifest(manifest);
                    }
                    seed.report("Skup vec postoji; nije izvrsen nijedan INSERT niti izmjena podataka.");
                    return;
                }
                require(!verifyOnly, "Manifest ne postoji. Prvo izricito pokrenite ucitavanje.");
                ObjectNode manifest = JSON.createObjectNode();
                manifest.put("version", 1);
                manifest.put("state", "prepared");
                manifest.put("seedDate", LocalDate.now(SARAJEVO).toString());
                manifest.put("databaseIdentity", identity);
                manifest.put("contentChecksum", checksum);
                manifest.putObject("rows");
                var seed = new PresentationData(connection, content, manifest);
                boolean commitAttempted = false;
                connection.setAutoCommit(false);
                try {
                    seed.preflight();
                    seed.populate();
                    seed.verifyOwnedRows();
                    writeManifest(manifest);
                    commitAttempted = true;
                    connection.commit();
                } catch (Exception exception) {
                    if (!commitAttempted) connection.rollback();
                    throw exception;
                }
                manifest.put("state", "ready");
                writeManifest(manifest);
                seed.report("Novi fikcionalni skup je ucitan u jednoj transakciji.");
            }
        } finally { database.clear(); }
    }

    private void preflight() throws Exception {
        List<String> names = new ArrayList<>();
        names.add(content.path("faculty").path("username").asText());
        for (JsonNode company : content.path("companies")) names.add(company.path("username").asText());
        for (JsonNode student : content.path("students")) names.add(student.path("username").asText());
        require(names.stream().distinct().count() == names.size(), "Sadrzaj ima ponovljeno korisnicko ime.");
        for (String username : names) {
            require(count("SELECT COUNT(*) FROM account WHERE username = ?", username) == 0,
                    "Korisnicko ime '" + username + "' vec postoji izvan ovog manifesta. Nista nije upisano.");
        }
        for (JsonNode student : content.path("students")) {
            require(count("SELECT COUNT(*) FROM student WHERE index_number = ? OR email = ?",
                    student.path("indexNumber").asText(), student.path("email").asText()) == 0,
                    "Indeks ili email za '" + student.path("username").asText() + "' vec postoji. Nista nije upisano.");
        }
        for (JsonNode internship : content.path("internships")) {
            for (JsonNode technology : internship.path("technologies")) {
                require(count("SELECT COUNT(*) FROM technology WHERE technology_name = ?", technology.asText()) == 1,
                        "Nedostaje tehnologija '" + technology.asText() + "'. Nista nije upisano.");
            }
        }
    }

    private void populate() throws Exception {
        var encoder = new BCryptPasswordEncoder();
        insert("account", "faculty", fields("username", text(content.path("faculty"), "username"),
                "password_hash", encoder.encode(text(content.path("faculty"), "password")),
                "role", "FACULTY", "is_active", true, "created_at", instant(today.minusDays(200))));
        int index = 0;
        for (JsonNode company : content.path("companies")) {
            String key = "company:" + index++;
            long account = insert("account", key, fields("username", text(company, "username"),
                    "password_hash", encoder.encode(text(content, "companyPassword")), "role", "COMPANY",
                    "is_active", company.path("active").asBoolean(), "created_at", instant(today.minusDays(190))));
            insert("company", key, fields("account_id", account, "company_name", text(company, "name")));
        }
        index = 0;
        for (JsonNode student : content.path("students")) {
            String key = "student:" + index++;
            long account = insert("account", key, fields("username", text(student, "username"),
                    "password_hash", encoder.encode(text(content, "studentPassword")), "role", "STUDENT",
                    "is_active", true, "created_at", instant(today.minusDays(185))));
            long studentId = insert("student", key, fields("account_id", account, "index_number", text(student, "indexNumber"),
                    "first_name", text(student, "firstName"), "last_name", text(student, "lastName"),
                    "email", text(student, "email"), "address", text(student, "address"),
                    "date_of_birth", LocalDate.parse(text(student, "birthDate"))));
            int item = 0;
            for (JsonNode qualification : student.path("qualifications")) {
                insert("student_qualification", key + ":" + item++, fields("student_id", studentId,
                        "qualification_type", text(qualification, "type"), "institution_name", text(qualification, "institution"),
                        "title", text(qualification, "title"), "start_date", LocalDate.parse(text(qualification, "start")),
                        "end_date", qualification.path("end").isNull() ? null : LocalDate.parse(text(qualification, "end")),
                        "description", text(qualification, "description")));
            }
            item = 0;
            for (JsonNode experience : student.path("experiences")) {
                insert("student_experience", key + ":" + item++, fields("student_id", studentId,
                        "experience_type", text(experience, "type"), "organization_name", text(experience, "organization"),
                        "position_title", text(experience, "position"), "start_date", LocalDate.parse(text(experience, "start")),
                        "end_date", LocalDate.parse(text(experience, "end")), "description", text(experience, "description")));
            }
            item = 0;
            for (JsonNode skill : student.path("skills")) {
                insert("student_skill", key + ":" + item++, fields("student_id", studentId,
                        "skill_name", text(skill, "name"), "proficiency_level", text(skill, "level")));
            }
            item = 0;
            for (JsonNode interest : student.path("interests")) {
                insert("student_interest", key + ":" + item++, fields("student_id", studentId, "interest_name", interest.asText()));
            }
        }
        index = 0;
        for (JsonNode internship : content.path("internships")) {
            String key = "internship:" + index++;
            Period period = period(internship);
            String status = period.kind().equals("draft") ? "DRAFT"
                    : List.of("ongoing", "finished").contains(period.kind()) ? "CLOSED" : "PUBLISHED";
            LocalDateTime published = status.equals("DRAFT") ? null : instant(period.deadline().isBefore(today)
                    ? period.deadline().minusDays(14) : today.minusDays(14));
            long internshipId = insert("internship", key, fields("company_id", id("company", "company:" + internship.path("company").asInt()),
                    "title", text(internship, "title"), "description", text(internship, "description"),
                    "period_start_date", period.start(), "period_end_date", period.end(), "application_deadline", period.deadline(),
                    "requirements", text(internship, "requirements"), "restrictions", text(internship, "restrictions"),
                    "status", status, "published_at", published, "created_at", published == null ? instant(today.minusDays(5)) : published,
                    "updated_at", instant(today.minusDays(1))));
            int technologyIndex = 0;
            for (JsonNode technology : internship.path("technologies")) {
                long technologyId = scalar("SELECT technology_id FROM technology WHERE technology_name = ?", technology.asText());
                insert("internship_technology", key + ":" + technologyIndex++, fields("internship_id", internshipId, "technology_id", technologyId));
            }
        }
        index = 0;
        for (JsonNode application : content.path("applications")) {
            int internshipIndex = application.path("internship").asInt();
            Period period = period(content.path("internships").get(internshipIndex));
            LocalDate applied = period.deadline().isBefore(today) ? period.deadline().minusDays(2) : today.minusDays(4);
            String status = text(application, "status");
            LocalDateTime decision = status.equals("PENDING") ? null : instant(applied.plusDays(1));
            long applicationId = insert("internship_application", "application:" + index++, fields(
                    "internship_id", id("internship", "internship:" + internshipIndex),
                    "student_id", id("student", "student:" + application.path("student").asInt()),
                    "status", status, "applied_at", instant(applied), "decision_at", decision));
            if (status.equals("ACCEPTED")) {
                insert("placement", "placement:" + internshipIndex,
                        fields("internship_application_id", applicationId, "created_at", decision));
            }
        }
        for (JsonNode log : content.path("logs")) {
            int internshipIndex = log.path("internship").asInt();
            Period period = period(content.path("internships").get(internshipIndex));
            LocalDate week = period.start().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            int number = 0;
            for (JsonNode entry : log.path("entries")) {
                LocalDate written = week.plusDays(6).isAfter(period.end()) ? period.end() : week.plusDays(6);
                require(!written.isAfter(today), "Dnevnik ne smije biti unaprijed popunjen.");
                insert("weekly_log", "log:" + internshipIndex + ":" + number++, fields(
                        "placement_id", id("placement", "placement:" + internshipIndex), "week_start_date", week,
                        "activities", text(entry, "activities"), "learnings", text(entry, "learnings"), "obstacles", text(entry, "obstacles"),
                        "created_at", instant(written), "updated_at", instant(written)));
                week = week.plusWeeks(1);
            }
        }
        for (JsonNode evaluation : content.path("evaluations")) {
            int internshipIndex = evaluation.path("internship").asInt();
            Period period = period(content.path("internships").get(internshipIndex));
            require(period.end().isBefore(today), "Procjena je dozvoljena samo za zavrsenu praksu.");
            for (String role : List.of("company", "faculty")) {
                if (!evaluation.has(role + "Grade")) continue;
                insert(role + "_evaluation", "evaluation:" + internshipIndex, fields(
                        "placement_id", id("placement", "placement:" + internshipIndex),
                        "grade", evaluation.path(role + "Grade").asInt(), "comment", text(evaluation, role + "Comment"),
                        "created_at", instant(period.end().plusDays(role.equals("company") ? 3 : 5)),
                        "updated_at", instant(period.end().plusDays(role.equals("company") ? 3 : 5))));
            }
        }
    }

    private long insert(String table, String key, LinkedHashMap<String, Object> values) throws Exception {
        require(PRIMARY_KEYS.containsKey(table) || table.equals("internship_technology"), "Nepoznata tabela u sadrzaju.");
        String placeholders = String.join(", ", java.util.Collections.nCopies(values.size(), "?"));
        String sql = "INSERT INTO `" + table + "` (" + String.join(", ", values.keySet()) + ") VALUES (" + placeholders + ")";
        long generatedId = 0;
        try (var statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            int parameter = 1;
            for (Object value : values.values()) statement.setObject(parameter++, value);
            require(statement.executeUpdate() == 1, "Nije dodat ocekivani zapis: " + table);
            if (PRIMARY_KEYS.containsKey(table)) {
                try (var keys = statement.getGeneratedKeys()) {
                    require(keys.next(), "Nedostaje identifikator novog zapisa.");
                    generatedId = keys.getLong(1);
                }
            }
        }
        ObjectNode reference = rows.withObject(table).putObject(key);
        if (PRIMARY_KEYS.containsKey(table)) reference.put(PRIMARY_KEYS.get(table), generatedId);
        for (var field : values.entrySet()) {
            if (field.getKey().endsWith("_id")) reference.put(field.getKey(), ((Number) field.getValue()).longValue());
        }
        if (table.equals("account")) reference.put("role", values.get("role").toString());
        return generatedId;
    }

    private void verifyOwnedRows() throws Exception {
        var tables = rows.fields();
        while (tables.hasNext()) {
            var table = tables.next();
            require(PRIMARY_KEYS.containsKey(table.getKey()) || table.getKey().equals("internship_technology"), "Nepoznata tabela u manifestu.");
            var references = table.getValue().fields();
            while (references.hasNext()) {
                var entry = references.next();
                List<Object> values = new ArrayList<>();
                List<String> conditions = new ArrayList<>();
                var fields = entry.getValue().fields();
                while (fields.hasNext()) {
                    var field = fields.next();
                    require(field.getKey().equals("role") || field.getKey().matches("[a-z_]+_id"), "Neispravna kolona manifesta.");
                    conditions.add("`" + field.getKey() + "` = ?");
                    values.add(field.getValue().isNumber() ? field.getValue().asLong() : field.getValue().asText());
                }
                require(!conditions.isEmpty() && count("SELECT COUNT(*) FROM `" + table.getKey() + "` WHERE "
                        + String.join(" AND ", conditions), values.toArray()) == 1,
                        "Manifest i baza se ne podudaraju: " + table.getKey() + "/" + entry.getKey() + ". Nista nije prepisano.");
            }
        }
    }

    private void report(String message) throws Exception {
        ObjectNode report = JSON.createObjectNode();
        report.put("message", message);
        report.put("seedDate", today.toString());
        ObjectNode counts = report.putObject("ownedRows");
        var tables = rows.fields();
        while (tables.hasNext()) { var table = tables.next(); counts.put(table.getKey(), table.getValue().size()); }
        ObjectNode checks = report.putObject("databaseChecks");
        String applications = ownedIds("internship_application");
        String placements = ownedIds("placement");
        String internships = ownedIds("internship");
        checks.put("invalidApplicationPlacementPairs", count("""
                SELECT COUNT(*) FROM internship_application a
                LEFT JOIN placement p ON p.internship_application_id = a.internship_application_id
                WHERE a.internship_application_id IN (%s)
                  AND ((a.status = 'ACCEPTED' AND p.placement_id IS NULL)
                    OR (a.status <> 'ACCEPTED' AND p.placement_id IS NOT NULL)
                    OR (a.status = 'PENDING' AND a.decision_at IS NOT NULL)
                    OR (a.status <> 'PENDING' AND a.decision_at IS NULL))
                """.formatted(applications)));
        checks.put("invalidLogWeeks", count("""
                SELECT COUNT(*) FROM weekly_log w
                JOIN placement p ON p.placement_id = w.placement_id
                JOIN internship_application a ON a.internship_application_id = p.internship_application_id
                JOIN internship i ON i.internship_id = a.internship_id
                WHERE p.placement_id IN (%s)
                  AND (WEEKDAY(w.week_start_date) <> 0 OR w.week_start_date > i.period_end_date
                    OR DATE_ADD(w.week_start_date, INTERVAL 6 DAY) < i.period_start_date)
                """.formatted(placements)));
        checks.put("partialWeekLogs", count("""
                SELECT COUNT(*) FROM weekly_log w
                JOIN placement p ON p.placement_id = w.placement_id
                JOIN internship_application a ON a.internship_application_id = p.internship_application_id
                JOIN internship i ON i.internship_id = a.internship_id
                WHERE p.placement_id IN (%s)
                  AND (w.week_start_date < i.period_start_date
                    OR DATE_ADD(w.week_start_date, INTERVAL 6 DAY) > i.period_end_date)
                """.formatted(placements)));
        checks.put("evaluationsBeforeCompletion", count("""
                SELECT COUNT(*) FROM (
                    SELECT placement_id FROM company_evaluation
                    UNION ALL SELECT placement_id FROM faculty_evaluation
                ) e JOIN placement p ON p.placement_id = e.placement_id
                JOIN internship_application a ON a.internship_application_id = p.internship_application_id
                JOIN internship i ON i.internship_id = a.internship_id
                WHERE p.placement_id IN (%s) AND i.period_end_date >= ?
                """.formatted(placements), LocalDate.now(SARAJEVO)));
        ObjectNode statuses = report.putObject("applicationStatuses");
        for (String status : List.of("PENDING", "ACCEPTED", "REJECTED")) {
            statuses.put(status, count("SELECT COUNT(*) FROM internship_application WHERE internship_application_id IN ("
                    + applications + ") AND status = ?", status));
        }
        ObjectNode offerStatuses = report.putObject("internshipStatuses");
        for (String status : List.of("DRAFT", "PUBLISHED", "CLOSED")) {
            offerStatuses.put(status, count("SELECT COUNT(*) FROM internship WHERE internship_id IN ("
                    + internships + ") AND status = ?", status));
        }
        ObjectNode scenarios = report.putObject("scenarios");
        scenarios.put("studentsWithoutApplications", count("SELECT COUNT(*) FROM student s WHERE s.student_id IN ("
                + ownedIds("student") + ") AND NOT EXISTS (SELECT 1 FROM internship_application a WHERE a.student_id = s.student_id)"));
        scenarios.put("ongoingPlacements", count("""
                SELECT COUNT(*) FROM placement p
                JOIN internship_application a ON a.internship_application_id = p.internship_application_id
                JOIN internship i ON i.internship_id = a.internship_id
                WHERE p.placement_id IN (%s) AND i.period_start_date <= ? AND i.period_end_date >= ?
                """.formatted(placements), LocalDate.now(SARAJEVO), LocalDate.now(SARAJEVO)));
        scenarios.put("finishedPlacements", count("""
                SELECT COUNT(*) FROM placement p
                JOIN internship_application a ON a.internship_application_id = p.internship_application_id
                JOIN internship i ON i.internship_id = a.internship_id
                WHERE p.placement_id IN (%s) AND i.period_end_date < ?
                """.formatted(placements), LocalDate.now(SARAJEVO)));
        require(checks.path("invalidApplicationPlacementPairs").asLong() == 0
                && checks.path("invalidLogWeeks").asLong() == 0
                && checks.path("evaluationsBeforeCompletion").asLong() == 0,
                "Provjera je nasla neispravnu poslovnu vezu u prezentacionom skupu.");
        System.out.println(JSON.writerWithDefaultPrettyPrinter().writeValueAsString(report));
    }

    private String ownedIds(String table) {
        List<String> identifiers = new ArrayList<>();
        for (JsonNode reference : rows.path(table)) {
            long identifier = reference.path(PRIMARY_KEYS.get(table)).asLong();
            require(identifier > 0, "Neispravan identifikator manifesta.");
            identifiers.add(Long.toString(identifier));
        }
        require(!identifiers.isEmpty(), "Manifest nema ocekivane zapise: " + table);
        return String.join(",", identifiers);
    }

    private long id(String table, String key) {
        JsonNode reference = rows.path(table).path(key).path(PRIMARY_KEYS.get(table));
        require(reference.isIntegralNumber(), "Nedostaje interna veza: " + table + "/" + key);
        return reference.asLong();
    }

    private long count(String sql, Object... parameters) throws Exception { return scalar(sql, parameters); }

    private long scalar(String sql, Object... parameters) throws Exception {
        try (var query = connection.prepareStatement(sql)) {
            for (int index = 0; index < parameters.length; index++) query.setObject(index + 1, parameters[index]);
            try (var result = query.executeQuery()) {
                require(result.next(), "Nedostaje ocekivani rezultat provjere.");
                return result.getLong(1);
            }
        }
    }

    private record Period(String kind, LocalDate start, LocalDate end, LocalDate deadline) {}

    private Period period(JsonNode internship) {
        String kind = text(internship, "kind");
        return switch (kind) {
            case "finished" -> new Period(kind, today.minusDays(84), today.minusDays(35), today.minusDays(98));
            case "ongoing" -> new Period(kind, today.minusDays(21), today.plusDays(28), today.minusDays(35));
            case "expired" -> new Period(kind, today.plusDays(10), today.plusDays(52), today.minusDays(2));
            case "future", "draft" -> new Period(kind, today.plusDays(21), today.plusDays(70), today.plusDays(14));
            default -> throw new IllegalStateException("Nepoznata vrsta perioda.");
        };
    }

    private static LocalDateTime instant(LocalDate date) {
        return date.atTime(10, 0).atZone(SARAJEVO).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    private static LinkedHashMap<String, Object> fields(Object... pairs) {
        LinkedHashMap<String, Object> result = new LinkedHashMap<>();
        for (int index = 0; index < pairs.length; index += 2) result.put((String) pairs[index], pairs[index + 1]);
        return result;
    }

    private static String text(JsonNode node, String key) { return node.path(key).asText(); }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    private static void writeManifest(ObjectNode manifest) throws Exception {
        Path temporary = DIRECTORY.resolve("local-manifest.pending.json");
        Files.writeString(temporary, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(manifest) + "\n", StandardCharsets.UTF_8);
        Files.move(temporary, MANIFEST, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }
}
