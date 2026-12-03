package ba.prakse.recommendation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class GroqClientTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private HttpServer server;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void requestsStrictScoresAndReadsTheirJsonEnvelope() throws Exception {
        var request = new AtomicReference<JsonNode>();
        var authorization = new AtomicReference<String>();
        String content = """ 
                {"scores":[{"internshipId":12,"score":0.8,"explanation":"Odgovara vještinama."}]}
                """;
        String reply = mapper.writeValueAsString(Map.of("choices",
                List.of(Map.of("finish_reason", "stop", "message", Map.of("content", content)))));
        server.createContext("/openai/v1/chat/completions", exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            request.set(mapper.readTree(exchange.getRequestBody()));
            var bytes = reply.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            try (var output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        });
        server.start();

        var rows = client().evaluate(Map.of("skills", List.of("Java")), List.of(Map.of("internshipId", 12)));

        assertThat(rows.get(0).path("score").asDouble()).isEqualTo(0.8);
        assertThat(authorization.get()).isEqualTo("Bearer test-only-key");
        assertThat(request.get().at("/response_format/json_schema/strict").asBoolean()).isTrue();
        assertThat(request.get().at("/messages/1/content").asText()).contains("Java", "internshipId");
    }

    @Test
    void preservesRateLimitStatusForFallback() {
        server.createContext("/openai/v1/chat/completions", exchange -> {
            exchange.sendResponseHeaders(429, -1);
            exchange.close();
        });
        server.start();

        assertThatThrownBy(() -> client().evaluate(Map.of(), List.of()))
                .isInstanceOf(RecommendationException.class)
                .extracting(error -> ((RecommendationException) error).status())
                .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    private GroqClient client() {
        URI endpoint = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/openai/v1/chat/completions");
        return new GroqClient(mapper, "test-only-key", "openai/gpt-oss-20b", endpoint, 3, 256);
    }
}
