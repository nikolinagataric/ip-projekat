package ba.prakse.faculty.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ba.prakse.faculty.dto.ApiModels.Company;
import ba.prakse.faculty.dto.ApiModels.Me;
import ba.prakse.faculty.dto.ApiModels.Page;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BackendClientTest {

    private HttpServer server;
    private String baseUrl;
    private Route route;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        server.createContext("/", exchange -> {
            try {
                write(exchange, route.handle(exchange));
            } catch (Exception exception) {
                write(exchange, new TestResponse(500, "{\"error\":\"test server failure\"}", Map.of()));
            } finally {
                exchange.close();
            }
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void deserializesMeAndCompanyPageWithUnknownFields() throws Exception {
        route = exchange -> switch (exchange.getRequestURI().getPath()) {
            case "/api/auth/me" -> json(200, """
                    {"accountId":7,"username":"faculty","role":"FACULTY","displayName":"Fakultet","unknown":"ignored"}
                    """);
            case "/api/faculty/companies" -> json(200, """
                    {"items":[{"companyId":4,"companyName":"Firma","username":"firma","active":true,"unknown":"ignored"}],
                    "page":2,"size":20,"total":21,"unknown":"ignored"}
                    """);
            default -> json(404, "{\"error\":\"not found\"}");
        };
        BackendClient client = client();
        HttpSession session = session();

        Me me = client.me(session);
        Page<Company> companies = client.companies(session, 2);

        assertEquals(7, me.getAccountId());
        assertEquals("FACULTY", me.getRole());
        assertEquals(21, companies.getTotal());
        assertEquals("Firma", companies.getItems().get(0).getCompanyName());
    }

    @Test
    void listsKeepPagesAndFiltersWithoutSearchParameter() throws Exception {
        List<String> requests = new ArrayList<>();
        route = exchange -> {
            requests.add(exchange.getRequestURI().toString());
            return json(200, "{\"items\":[],\"page\":2,\"size\":20,\"total\":60}");
        };
        BackendClient client = client();
        HttpSession session = session();

        assertEquals(2, client.companies(session, 2).getPage());
        assertEquals(2, client.students(session, "false", 2).getPage());
        assertEquals(2, client.internships(session, "PUBLISHED", "4", 2).getPage());
        assertEquals(List.of(
                "/api/faculty/companies?page=2&size=20",
                "/api/faculty/students?page=2&size=20&active=false",
                "/api/faculty/internships?page=2&size=20&status=PUBLISHED&technologyId=4"), requests);
    }

    @Test
    void preservesBackendUnauthorizedAndForbiddenStatuses() {
        AtomicInteger calls = new AtomicInteger();
        route = exchange -> calls.incrementAndGet() == 1
                ? json(401, "not json")
                : json(403, "{\"error\":\"Nedozvoljen pristup.\"}");
        BackendClient client = client();

        BackendException unauthorized = assertThrows(BackendException.class, () -> client.me(session()));
        BackendException forbidden = assertThrows(BackendException.class, () -> client.me(session()));

        assertEquals(401, unauthorized.getStatusCode());
        assertEquals(403, forbidden.getStatusCode());
        assertEquals("Nedozvoljen pristup.", forbidden.getMessage());
    }

    @Test
    void reportsBadJsonFromSuccessfulResponseAsGatewayError() {
        route = exchange -> json(200, "not json");

        BackendException exception = assertThrows(BackendException.class, () -> client().me(session()));

        assertEquals(502, exception.getStatusCode());
    }

    @Test
    void loginAndProtectedMutationSendCsrfFromBackend() throws Exception {
        AtomicInteger csrfCalls = new AtomicInteger();
        AtomicBoolean loginCsrf = new AtomicBoolean();
        AtomicBoolean mutationCsrf = new AtomicBoolean();
        AtomicBoolean authenticatedCookie = new AtomicBoolean();
        route = exchange -> switch (exchange.getRequestURI().getPath()) {
            case "/api/auth/csrf" -> {
                csrfCalls.incrementAndGet();
                yield response(200, "{\"token\":\"csrf-token\",\"headerName\":\"X-Test-Csrf\"}",
                        Map.of("Set-Cookie", "BACKEND=authenticated; Path=/"));
            }
            case "/api/auth/login" -> {
                loginCsrf.set("csrf-token".equals(exchange.getRequestHeaders().getFirst("X-Test-Csrf"))
                        && readBody(exchange).contains("username=faculty"));
                yield json(200, "{\"accountId\":7,\"username\":\"faculty\",\"role\":\"FACULTY\"}");
            }
            case "/api/faculty/companies/4/activation" -> {
                mutationCsrf.set("csrf-token".equals(exchange.getRequestHeaders().getFirst("X-Test-Csrf")));
                authenticatedCookie.set(cookie(exchange).contains("BACKEND=authenticated"));
                yield json(200, "{\"companyId\":4,\"companyName\":\"Firma\",\"username\":\"firma\",\"active\":false}");
            }
            default -> json(404, "{\"error\":\"not found\"}");
        };
        BackendClient client = client();
        HttpSession session = session();

        client.login(session, "faculty", "secret");
        client.activate(session, 4, false);

        assertTrue(loginCsrf.get());
        assertTrue(mutationCsrf.get());
        assertTrue(authenticatedCookie.get());
        assertTrue(csrfCalls.get() >= 3);
    }

    @Test
    void isolatesBackendCookiesAndClearsThemAfterLogout() throws Exception {
        AtomicBoolean secondSessionHadCookie = new AtomicBoolean();
        AtomicBoolean cookieClearedAfterLogout = new AtomicBoolean();
        AtomicInteger unauthenticatedMeCalls = new AtomicInteger();
        route = exchange -> switch (exchange.getRequestURI().getPath()) {
            case "/api/auth/csrf" -> response(200, "{\"token\":\"csrf-token\",\"headerName\":\"X-Test-Csrf\"}",
                    Map.of("Set-Cookie", "BACKEND=authenticated; Path=/"));
            case "/api/auth/login" -> json(200, "{\"accountId\":7,\"username\":\"faculty\",\"role\":\"FACULTY\"}");
            case "/api/auth/logout" -> json(200, "{\"loggedOut\":true}");
            case "/api/auth/me" -> {
                String requestCookie = cookie(exchange);
                if (requestCookie.contains("BACKEND=authenticated")) {
                    yield json(200, "{\"accountId\":7,\"username\":\"faculty\",\"role\":\"FACULTY\"}");
                }
                if (unauthenticatedMeCalls.incrementAndGet() == 1) {
                    secondSessionHadCookie.set(false);
                } else {
                    cookieClearedAfterLogout.set(true);
                }
                yield json(401, "{\"error\":\"Authentication required\"}");
            }
            default -> json(404, "{\"error\":\"not found\"}");
        };
        BackendClient client = client();
        HttpSession firstSession = session();
        HttpSession secondSession = session();

        client.login(firstSession, "faculty", "secret");
        BackendException secondSessionError = assertThrows(BackendException.class, () -> client.me(secondSession));
        client.logout(firstSession);
        BackendException afterLogout = assertThrows(BackendException.class, () -> client.me(firstSession));

        assertEquals(401, secondSessionError.getStatusCode());
        assertEquals(401, afterLogout.getStatusCode());
        assertFalse(secondSessionHadCookie.get());
        assertTrue(cookieClearedAfterLogout.get());
    }

    private BackendClient client() {
        return new BackendClient(baseUrl, Duration.ofSeconds(2));
    }

    private HttpSession session() {
        Map<String, Object> attributes = new HashMap<>();
        return (HttpSession) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {HttpSession.class},
                (proxy, method, arguments) -> switch (method.getName()) {
                    case "getAttribute" -> attributes.get(arguments[0]);
                    case "setAttribute" -> {
                        attributes.put((String) arguments[0], arguments[1]);
                        yield null;
                    }
                    case "removeAttribute" -> {
                        attributes.remove(arguments[0]);
                        yield null;
                    }
                    case "invalidate" -> {
                        attributes.clear();
                        yield null;
                    }
                    case "getId" -> "test-session";
                    case "isNew" -> false;
                    default -> defaultValue(method.getReturnType());
                }
        );
    }

    private Object defaultValue(Class<?> returnType) {
        if (!returnType.isPrimitive()) {
            return null;
        }
        if (returnType == boolean.class) {
            return false;
        }
        if (returnType == long.class) {
            return 0L;
        }
        if (returnType == double.class) {
            return 0D;
        }
        if (returnType == float.class) {
            return 0F;
        }
        if (returnType == char.class) {
            return '\0';
        }
        return 0;
    }

    private TestResponse json(int status, String body) {
        return response(status, body, Map.of());
    }

    private TestResponse response(int status, String body, Map<String, String> headers) {
        return new TestResponse(status, body, headers);
    }

    private String cookie(HttpExchange exchange) {
        String cookie = exchange.getRequestHeaders().getFirst("Cookie");
        return cookie == null ? "" : cookie;
    }

    private String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private void write(HttpExchange exchange, TestResponse response) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        response.headers().forEach((name, value) -> exchange.getResponseHeaders().set(name, value));
        byte[] body = response.body().getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(response.status(), body.length);
        exchange.getResponseBody().write(body);
    }

    private interface Route {
        TestResponse handle(HttpExchange exchange) throws Exception;
    }

    private record TestResponse(int status, String body, Map<String, String> headers) {
    }
}
