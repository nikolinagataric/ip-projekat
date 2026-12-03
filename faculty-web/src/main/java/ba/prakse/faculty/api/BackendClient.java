package ba.prakse.faculty.api;

import ba.prakse.faculty.dto.ApiModels.Company;
import ba.prakse.faculty.dto.ApiModels.Csrf;
import ba.prakse.faculty.dto.ApiModels.Error;
import ba.prakse.faculty.dto.ApiModels.Internship;
import ba.prakse.faculty.dto.ApiModels.InternshipDetail;
import ba.prakse.faculty.dto.ApiModels.Me;
import ba.prakse.faculty.dto.ApiModels.Page;
import ba.prakse.faculty.dto.ApiModels.Technology;
import ba.prakse.faculty.dto.ApiModels.Student;
import ba.prakse.faculty.dto.ApiModels.ImportResult;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpSession;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Odavde fakultetski portal poziva zajednički backend uz njegovu sesiju i CSRF.
public final class BackendClient {

    private final String baseUrl;
    private final Duration requestTimeout;
    private final Duration connectTimeout;
    private final ObjectMapper objectMapper;

    public BackendClient(String baseUrl, Duration requestTimeout) {
        this(baseUrl, requestTimeout, requestTimeout);
    }

    public BackendClient(String baseUrl, Duration requestTimeout, Duration connectTimeout) {
        this.baseUrl = baseUrl;
        this.requestTimeout = requestTimeout;
        this.connectTimeout = connectTimeout;
        objectMapper = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public Me login(HttpSession session, String username, String password) throws Exception {
        BackendSession backendSession = backendSession(session);
        Csrf csrf = csrf(backendSession);
        String form = "username=" + encode(username) + "&password=" + encode(password);
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/auth/login"))
                .timeout(requestTimeout)
                .header(csrf.getHeaderName(), csrf.getToken())
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        Me result = read(backendSession.httpClient().send(request, HttpResponse.BodyHandlers.ofString()), Me.class);
        csrf(backendSession);
        return result;
    }

    public Me me(HttpSession session) throws Exception {
        return read(request(session, "GET", "/api/auth/me", null, false), Me.class);
    }

    public void logout(HttpSession session) throws Exception {
        BackendSession backendSession = backendSession(session);
        read(request(session, "POST", "/api/auth/logout", null, true), new TypeReference<Map<String, Object>>() {
        });
        backendSession.clearCookies();
    }

    public Page<Company> companies(HttpSession session, int page) throws Exception {
        String path = "/api/faculty/companies?page=" + page + "&size=20";
        return read(request(session, "GET", path, null, false), new TypeReference<Page<Company>>() {
        });
    }

    public void createCompany(HttpSession session, Map<String, Object> body) throws Exception {
        read(request(session, "POST", "/api/faculty/companies", objectMapper.writeValueAsString(body), true), Company.class);
    }

    public void activate(HttpSession session, long companyId, boolean active) throws Exception {
        read(
                request(
                        session,
                        "PATCH",
                        "/api/faculty/companies/" + companyId + "/activation",
                        objectMapper.writeValueAsString(Map.of("active", active)),
                        true
                ),
                Company.class
        );
    }

    public Page<Student> students(HttpSession session, String active, int page) throws Exception {
        String path = "/api/faculty/students?page=" + page + "&size=20"
                + optional("active", active);
        return read(request(session, "GET", path, null, false), new TypeReference<Page<Student>>() { });
    }

    public Student student(HttpSession session, long studentId) throws Exception {
        return read(request(session, "GET", "/api/faculty/students/" + studentId, null, false), Student.class);
    }

    public Student createStudent(HttpSession session, Map<String, Object> body) throws Exception {
        return read(request(session, "POST", "/api/faculty/students",
                objectMapper.writeValueAsString(body), true), Student.class);
    }

    public Student updateStudent(HttpSession session, long studentId, Map<String, Object> body) throws Exception {
        return read(request(session, "PUT", "/api/faculty/students/" + studentId,
                objectMapper.writeValueAsString(body), true), Student.class);
    }

    public Student activateStudent(HttpSession session, long studentId, boolean active) throws Exception {
        return read(request(session, "PATCH", "/api/faculty/students/" + studentId + "/activation",
                objectMapper.writeValueAsString(Map.of("active", active)), true), Student.class);
    }

    public void deleteStudent(HttpSession session, long studentId) throws Exception {
        requireSuccess(request(session, "DELETE", "/api/faculty/students/" + studentId, null, true));
    }

    public ImportResult importStudents(HttpSession session, byte[] csv) throws Exception {
        BackendSession backendSession = backendSession(session);
        Csrf token = csrf(backendSession);
        String boundary = "----Prakse" + UUID.randomUUID();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(("--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"students.csv\"\r\n"
                + "Content-Type: text/csv; charset=UTF-8\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(csv);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/faculty/students/import"))
                .timeout(requestTimeout)
                .header(token.getHeaderName(), token.getToken())
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                .build();
        return read(backendSession.httpClient().send(request, HttpResponse.BodyHandlers.ofString()), ImportResult.class);
    }

    public List<Technology> technologies(HttpSession session) throws Exception {
        return read(request(session, "GET", "/api/technologies", null, false), new TypeReference<List<Technology>>() {
        });
    }

    public Page<Internship> internships(
            HttpSession session,
            String status,
            String technologyId,
            int page
    ) throws Exception {
        String path = "/api/faculty/internships?page=" + page + "&size=20"
                + optional("status", status)
                + optional("technologyId", technologyId);
        return read(request(session, "GET", path, null, false), new TypeReference<Page<Internship>>() {
        });
    }

    public InternshipDetail internship(HttpSession session, long internshipId) throws Exception {
        return read(request(session, "GET", "/api/faculty/internships/" + internshipId, null, false),
                InternshipDetail.class);
    }

    public Page<Map<String, Object>> placements(HttpSession session, int page) throws Exception {
        return read(request(session, "GET", "/api/faculty/placements?page=" + page + "&size=20", null, false), new TypeReference<Page<Map<String, Object>>>() { });
    }

    public List<Map<String, Object>> weeklyLogs(HttpSession session, long placementId) throws Exception {
        return read(request(session, "GET", "/api/faculty/placements/" + placementId + "/weekly-logs", null, false), new TypeReference<List<Map<String, Object>>>() { });
    }

    public Map<String, Object> placement(HttpSession session, long placementId) throws Exception {
        return read(request(session, "GET", "/api/faculty/placements/" + placementId, null, false), new TypeReference<Map<String, Object>>() { });
    }

    public Map<String, Object> evaluations(HttpSession session, long placementId) throws Exception {
        return read(request(session, "GET", "/api/faculty/placements/" + placementId + "/evaluations", null, false),
                new TypeReference<Map<String, Object>>() { });
    }

    public Map<String, Object> saveEvaluation(
            HttpSession session,
            long placementId,
            int grade,
            String comment
    ) throws Exception {
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("grade", grade);
        body.put("comment", comment);
        return read(request(session, "PUT", "/api/faculty/placements/" + placementId + "/evaluation",
                objectMapper.writeValueAsString(body), true), new TypeReference<Map<String, Object>>() { });
    }

    private BackendSession backendSession(HttpSession session) {
        BackendSession value = (BackendSession) session.getAttribute("backend");
        if (value == null) {
            value = new BackendSession(connectTimeout);
            session.setAttribute("backend", value);
        }
        return value;
    }

    private HttpResponse<String> request(HttpSession session, String method, String path, String body, boolean csrf)
            throws Exception {
        BackendSession backendSession = backendSession(session);
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(requestTimeout);
        if (csrf) {
            Csrf token = csrf(backendSession);
            request.header(token.getHeaderName(), token.getToken());
        }
        if (body == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            request.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body));
        }
        return backendSession.httpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private Csrf csrf(BackendSession session) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/auth/csrf"))
                .timeout(requestTimeout)
                .GET()
                .build();
        return read(session.httpClient().send(request, HttpResponse.BodyHandlers.ofString()), Csrf.class);
    }

    private <T> T read(HttpResponse<String> response, Class<T> type) throws BackendException {
        requireSuccess(response);
        try {
            return objectMapper.readValue(response.body(), type);
        } catch (Exception exception) {
            throw new BackendException(502, "Backend je vratio neispravan odgovor.");
        }
    }

    private <T> T read(HttpResponse<String> response, TypeReference<T> type) throws BackendException {
        requireSuccess(response);
        try {
            return objectMapper.readValue(response.body(), type);
        } catch (Exception exception) {
            throw new BackendException(502, "Backend je vratio neispravan odgovor.");
        }
    }

    private void requireSuccess(HttpResponse<String> response) throws BackendException {
        if (response.statusCode() / 100 != 2) {
            throw error(response);
        }
    }

    private BackendException error(HttpResponse<String> response) {
        String message = "Backend zahtjev nije uspio.";
        try {
            Error error = objectMapper.readValue(response.body(), Error.class);
            if (error.getError() != null && !error.getError().isBlank()) {
                message = error.getError();
            }
        } catch (Exception ignored) {
        }
        return new BackendException(response.statusCode(), message);
    }

    private String optional(String name, String value) {
        return value == null || value.isBlank() ? "" : "&" + name + "=" + encode(value);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
