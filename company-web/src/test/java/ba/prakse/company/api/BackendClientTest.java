package ba.prakse.company.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import ba.prakse.company.dto.ApiModels.Internship;
import ba.prakse.company.dto.ApiModels.Page;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BackendClientTest {

    private HttpServer server;
    private String baseUrl;
    private List<String> requestPaths;

    @BeforeEach
    void startServer() throws IOException {
        requestPaths = new ArrayList<>();
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        server.createContext("/", exchange -> {
            requestPaths.add(exchange.getRequestURI().toString());
            write(exchange, responseFor(exchange));
            exchange.close();
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void readsTechnologiesFromOnePageResponseWithoutDetailRequests() throws Exception {
        BackendClient client = client();

        Page<Internship> page = client.internships(session(), 0);

        assertEquals(2, page.getItems().size());
        assertEquals("Java", page.getItems().get(0).getTechnologies().get(0).getName());
        assertEquals("React", page.getItems().get(1).getTechnologies().get(0).getName());
        assertEquals(List.of("/api/company/internships?page=0&size=20"), requestPaths);
    }

    @Test
    void readsEmptyPageWithoutDetailRequests() throws Exception {
        BackendClient client = client();

        Page<Internship> page = client.internships(session(), 3);

        assertEquals(0, page.getItems().size());
        assertEquals(2, page.getTotal());
        assertEquals(List.of("/api/company/internships?page=3&size=20"), requestPaths);
    }

    @Test
    void loadsPlacementPageWithoutSearchParameter() throws Exception {
        Page<Map<String, Object>> page = client().placements(session(), 2);

        assertEquals(2, page.getPage());
        assertEquals(List.of("/api/company/placements?page=2&size=20"), requestPaths);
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
                    default -> null;
                }
        );
    }

    private TestResponse responseFor(HttpExchange exchange) {
        if ("/api/company/placements".equals(exchange.getRequestURI().getPath())) {
            return new TestResponse(200, "{\"items\":[],\"page\":2,\"size\":20,\"total\":40}");
        }
        if (!"/api/company/internships".equals(exchange.getRequestURI().getPath())) {
            return new TestResponse(404, "{\"error\":\"not found\"}");
        }
        if (exchange.getRequestURI().getQuery().contains("page=3")) {
            return new TestResponse(200, "{\"items\":[],\"page\":3,\"size\":20,\"total\":2}");
        }
        return new TestResponse(200, """
                {"items":[
                {"internshipId":10,"title":"Java praksa","periodStartDate":"2026-12-01","periodEndDate":"2026-12-31","applicationDeadline":"2026-11-20","status":"DRAFT","technologies":[{"technologyId":1,"name":"Java"}]},
                {"internshipId":11,"title":"React praksa","periodStartDate":"2026-12-01","periodEndDate":"2026-12-31","applicationDeadline":"2026-11-20","status":"PUBLISHED","technologies":[{"technologyId":2,"name":"React"}]}
                ],"page":0,"size":20,"total":2}
                """);
    }

    private void write(HttpExchange exchange, TestResponse response) throws IOException {
        byte[] body = response.body().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(response.status(), body.length);
        exchange.getResponseBody().write(body);
    }

    private record TestResponse(int status, String body) {
    }
}
