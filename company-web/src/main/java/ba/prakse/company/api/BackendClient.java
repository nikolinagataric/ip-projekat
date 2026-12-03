package ba.prakse.company.api;

import ba.prakse.company.dto.ApiModels.Csrf;
import ba.prakse.company.dto.ApiModels.Application;
import ba.prakse.company.dto.ApiModels.ApplicationDetail;
import ba.prakse.company.dto.ApiModels.Error;
import ba.prakse.company.dto.ApiModels.Internship;
import ba.prakse.company.dto.ApiModels.Me;
import ba.prakse.company.dto.ApiModels.Page;
import ba.prakse.company.dto.ApiModels.Technology;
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
import java.util.List;
import java.util.Map;

// Odavde kompanijski portal šalje zahtjeve zajedničkom backendu uz njegovu sesiju i CSRF.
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
        objectMapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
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

    public void changePassword(HttpSession session, String currentPassword, String newPassword) throws Exception {
        requireSuccess(request(session, "POST", "/api/company/password",
                objectMapper.writeValueAsString(Map.of("currentPassword", currentPassword, "newPassword", newPassword)), true));
    }

    public void logout(HttpSession session) throws Exception {
        BackendSession backendSession = backendSession(session);
        requireSuccess(request(session, "POST", "/api/auth/logout", null, true));
        backendSession.clearCookies();
    }

    public Page<Internship> internships(HttpSession session, int page) throws Exception {
        return read(request(session, "GET",
                "/api/company/internships?page=" + page + "&size=20", null, false),
                new TypeReference<Page<Internship>>() { });
    }

    public Internship internship(HttpSession session, long internshipId) throws Exception {
        return read(request(session, "GET", "/api/company/internships/" + internshipId, null, false), Internship.class);
    }

    public List<Technology> technologies(HttpSession session) throws Exception {
        return read(request(session, "GET", "/api/technologies", null, false), new TypeReference<List<Technology>>() { });
    }

    public Internship createInternship(HttpSession session, Map<String, Object> body) throws Exception {
        return read(request(session, "POST", "/api/company/internships", objectMapper.writeValueAsString(body), true),
                Internship.class);
    }

    public Internship updateInternship(HttpSession session, long internshipId, Map<String, Object> body)
            throws Exception {
        return read(request(session, "PUT", "/api/company/internships/" + internshipId,
                objectMapper.writeValueAsString(body), true), Internship.class);
    }

    public void publishInternship(HttpSession session, long internshipId) throws Exception {
        read(request(session, "POST", "/api/company/internships/" + internshipId + "/publish", null, true),
                Internship.class);
    }

    public void closeInternship(HttpSession session, long internshipId) throws Exception {
        read(request(session, "POST", "/api/company/internships/" + internshipId + "/close", null, true),
                Internship.class);
    }

    public void deleteInternship(HttpSession session, long internshipId) throws Exception {
        requireSuccess(request(session, "DELETE", "/api/company/internships/" + internshipId, null, true));
    }

    public Page<Application> applications(HttpSession session, Long internshipId, String status, int page)
            throws Exception {
        String path = "/api/company/applications?page=" + page + "&size=20"
                + (internshipId == null ? "" : "&internshipId=" + internshipId)
                + optional("status", status);
        return read(request(session, "GET", path, null, false), new TypeReference<Page<Application>>() { });
    }

    public ApplicationDetail application(HttpSession session, long applicationId) throws Exception {
        return read(request(session, "GET", "/api/company/applications/" + applicationId, null, false), ApplicationDetail.class);
    }

    public ApplicationDetail decideApplication(HttpSession session, long applicationId, String status) throws Exception {
        return read(request(session, "POST", "/api/company/applications/" + applicationId + "/decision",
                objectMapper.writeValueAsString(Map.of("status", status)), true), ApplicationDetail.class);
    }

    public HttpResponse<byte[]> applicationDocument(HttpSession session, long applicationId, String document)
            throws Exception {
        BackendSession backendSession = backendSession(session);
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/company/applications/" + applicationId
                        + "/" + document))
                .timeout(requestTimeout)
                .GET()
                .build();
        HttpResponse<byte[]> response = backendSession.httpClient().send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() / 100 != 2) {
            throw new BackendException(response.statusCode(), "Dokument nije dostupan.");
        }
        return response;
    }

    public Page<Map<String, Object>> placements(HttpSession session, int page) throws Exception {
        return read(request(session, "GET", "/api/company/placements?page=" + page + "&size=20", null, false), new TypeReference<Page<Map<String, Object>>>() { });
    }

    public List<Map<String, Object>> weeklyLogs(HttpSession session, long placementId) throws Exception {
        return read(request(session, "GET", "/api/company/placements/" + placementId + "/weekly-logs", null, false), new TypeReference<List<Map<String, Object>>>() { });
    }

    public Map<String, Object> placement(HttpSession session, long placementId) throws Exception {
        return read(request(session, "GET", "/api/company/placements/" + placementId, null, false), new TypeReference<Map<String, Object>>() { });
    }

    public Map<String, Object> evaluation(HttpSession session, long placementId) throws Exception {
        return read(request(session, "GET", "/api/company/placements/" + placementId + "/evaluation", null, false),
                new TypeReference<Map<String, Object>>() { });
    }

    public Map<String, Object> saveEvaluation(
            HttpSession session,
            long placementId,
            int grade,
            String comment
    ) throws Exception {
        return read(request(session, "PUT", "/api/company/placements/" + placementId + "/evaluation",
                objectMapper.writeValueAsString(Map.of("grade", grade, "comment", comment)), true),
                new TypeReference<Map<String, Object>>() { });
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
