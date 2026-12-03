package ba.prakse.recommendation;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class GeminiClientTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private HttpServer server;
    private final AtomicInteger requests = new AtomicInteger();

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    }

    @AfterEach
    void stop() { server.stop(0); }

    @Test
    void readsStructuredResponse() throws Exception {
        String result = "[{\"internshipId\":1,\"score\":0.8,\"explanation\":\"Odgovara\"}]";
        var content = Map.of("parts", List.of(Map.of("text", result)));
        var candidate = Map.of("finishReason", "STOP", "content", content);
        String body = mapper.writeValueAsString(Map.of("candidates", List.of(candidate)));
        respond(200, body, null);
        var response = client(2).evaluate(Map.of("skills", List.of("Java")), List.of(Map.of("internshipId", 1)));
        assertThat(response.get(0).path("internshipId").asInt()).isEqualTo(1);
        assertThat(requests).hasValue(1);
    }

    @Test
    void rejectsInvalidJsonAndBlockedOrIncompleteResponses() {
        String[] bodies = {"not-json", "{\"candidates\":[{\"finishReason\":\"MAX_TOKENS\"}]}",
                "{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}"};
        AtomicInteger index = new AtomicInteger();
        server.createContext("/", exchange -> {
            byte[] bytes = bodies[index.getAndIncrement()].getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            try (var output = exchange.getResponseBody()) { output.write(bytes); }
        });
        server.start();
        GeminiClient client = client(2);
        for (int i = 0; i < bodies.length; i++) {
            assertThatThrownBy(() -> client.evaluate(Map.of(), List.of()))
                    .isInstanceOf(RecommendationException.class)
                    .extracting(error -> ((RecommendationException) error).status())
                    .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    @Test
    void observesRetryAfterWithoutSendingAnotherRequest() {
        respond(429, "{}", "60");
        GeminiClient client = client(2);
        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> client.evaluate(Map.of(), List.of()))
                    .isInstanceOf(RecommendationException.class)
                    .extracting(error -> ((RecommendationException) error).status())
                    .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        }
        assertThat(requests).hasValue(1);
    }

    @Test
    void timeoutReturnsSafeError() {
        CountDownLatch release = new CountDownLatch(1);
        server.createContext("/", exchange -> {
            requests.incrementAndGet();
            try { release.await(3, TimeUnit.SECONDS); }
            catch (InterruptedException exception) { Thread.currentThread().interrupt(); }
            finally { exchange.close(); }
        });
        server.start();
        try {
            assertThatThrownBy(() -> client(1).evaluate(Map.of(), List.of()))
                    .isInstanceOf(RecommendationException.class)
                    .hasMessageContaining("nije dostupan");
            assertThat(requests).hasValue(1);
        } finally { release.countDown(); }
    }

    private void respond(int status, String body, String retryAfter) {
        server.createContext("/", exchange -> {
            requests.incrementAndGet();
            if (retryAfter != null) exchange.getResponseHeaders().add("Retry-After", retryAfter);
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            try (var output = exchange.getResponseBody()) { output.write(bytes); }
        });
        server.start();
    }

    private GeminiClient client(int timeout) {
        return new GeminiClient(mapper, "test-only-key", "test-model",
                "http://127.0.0.1:" + server.getAddress().getPort(), timeout, 10000, 1000);
    }
}
