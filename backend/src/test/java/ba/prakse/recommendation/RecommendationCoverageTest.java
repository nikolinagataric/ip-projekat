package ba.prakse.recommendation;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import ba.prakse.common.PageResponse;
import ba.prakse.internship.InternshipBrowseService;
import ba.prakse.internship.InternshipNotFoundException;
import ba.prakse.internship.StudentInternshipDetail;
import ba.prakse.internship.StudentInternshipSummary;
import ba.prakse.studentcv.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;

class RecommendationCoverageTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);
    private final StudentCvService cv = mock(StudentCvService.class);
    private final InternshipBrowseService browse = mock(InternshipBrowseService.class);
    private final GeminiClient gemini = mock(GeminiClient.class);
    private final RecommendationService service = new RecommendationService(cv, browse,
            new RecommendationModels(gemini, mock(GroqClient.class), "gemini"), 10);
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    @BeforeEach
    void setup() {
        var profile = new StudentProfile("INDEX-PRIVATE", "PRIVATE-FIRST", "PRIVATE-LAST", "private@example.test",
                "PRIVATE-PHONE", "PRIVATE-ADDRESS", LocalDate.of(2000, 1, 1));
        when(cv.get(7)).thenReturn(new StudentCvResponse(profile,
                List.of(new StudentQualification(987, "EDUCATION", "Fakultet", "Softver", DAY, null, "Opis")),
                List.of(new StudentExperience(988, "WORK", "Firma", "Razvoj", DAY, null, null)),
                List.of(new StudentSkill(989, "Java", "srednji")),
                List.of(new StudentInterest(990, "Backend")), true));
    }

    @Test
    void processesAllPagesAndBatchesRanksTiesAndReplacesClosedInternship() {
        page(0, IntStream.rangeClosed(1, 100).mapToObj(this::summary).toList());
        page(1, List.of(summary(101)));
        Set<Long> submitted = new HashSet<>();
        AtomicInteger id1Reads = new AtomicInteger();
        when(browse.getStudentInternship(anyLong())).thenAnswer(call -> {
            long id = call.getArgument(0);
            if (id == 1 && id1Reads.incrementAndGet() == 2) throw new InternshipNotFoundException();
            return detail(id);
        });
        when(gemini.evaluate(any(), anyList())).thenAnswer(call -> {
            List<Map<String, Object>> batch = call.getArgument(1);
            var result = mapper.createArrayNode();
            for (var item : batch) {
                long id = ((Number) item.get("internshipId")).longValue();
                assertThat(submitted.add(id)).isTrue();
                double score = id == 101 ? 1 : id <= 6 ? .9 : .1;
                result.addObject().put("internshipId", id).put("score", score).put("explanation", "Veza sa CV-om");
            }
            return result;
        });

        var result = service.recommend(7);

        assertThat(submitted).hasSize(101).contains(101L);
        verify(gemini, times(11)).evaluate(any(), anyList());
        verify(browse).listStudentInternships(null, null, null, 1, 100);
        assertThat(result).extracting(RecommendationService.Recommendation::internshipId)
                .containsExactly(101L, 2L, 3L, 4L, 5L);
        assertThat(result.get(0).score()).isEqualTo(1);
        assertThat(result.subList(1, 5)).allMatch(item -> item.score() == .9);
        assertThat(id1Reads).hasValue(2);
    }

    @ParameterizedTest(name = "Odbija: {0}")
    @MethodSource("invalidResponses")
    void rejectsInvalidProviderResponses(String description, String json) throws Exception {
        page(0, List.of(summary(1), summary(2)));
        when(browse.getStudentInternship(anyLong())).thenAnswer(call -> detail(call.getArgument(0)));
        when(gemini.evaluate(any(), anyList())).thenReturn(mapper.readTree(json));
        assertThatThrownBy(() -> service.recommend(7))
                .isInstanceOf(RecommendationException.class)
                .extracting(error -> ((RecommendationException) error).status())
                .isEqualTo(HttpStatus.BAD_GATEWAY);
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"TOO_MANY_REQUESTS", "SERVICE_UNAVAILABLE"})
    void backupReprocessesAllBatchesWithoutKeepingPrimaryScores(HttpStatus status) throws Exception {
        GroqClient groq = mock(GroqClient.class);
        when(groq.isConfigured()).thenReturn(true);
        var withBackup = new RecommendationService(cv, browse,
                new RecommendationModels(gemini, groq, "gemini"), 1);
        page(0, List.of(summary(1), summary(2)));
        when(browse.getStudentInternship(anyLong())).thenAnswer(call -> detail(call.getArgument(0)));
        when(gemini.evaluate(any(), anyList()))
                .thenReturn(mapper.readTree("[{\"internshipId\":1,\"score\":1,\"explanation\":\"Gemini\"}]"))
                .thenThrow(new RecommendationException(status, "Gemini greška"));
        when(groq.evaluate(any(), anyList())).thenReturn(
                mapper.readTree("[{\"internshipId\":1,\"score\":0.2,\"explanation\":\"Groq\"}]"),
                mapper.readTree("[{\"internshipId\":2,\"score\":0.7,\"explanation\":\"Groq\"}]"));

        var results = withBackup.recommend(7);

        assertThat(results).extracting(RecommendationService.Recommendation::internshipId).containsExactly(2L, 1L);
        assertThat(results).extracting(RecommendationService.Recommendation::score).containsExactly(0.7, 0.2);
        verify(groq, times(2)).evaluate(any(), anyList());
    }

    static Stream<Arguments> invalidResponses() {
        String valid = "{\"internshipId\":1,\"score\":0.5,\"explanation\":\"ok\"}";
        return Stream.of(
                Arguments.of("duplikat", "[" + valid + "," + valid + "]"),
                Arguments.of("nepoznat ID", "[" + valid + ",{\"internshipId\":3,\"score\":0.4,\"explanation\":\"ok\"}]"),
                Arguments.of("nedostaje ID", "[" + valid + ",{\"score\":0.4,\"explanation\":\"ok\"}]"),
                Arguments.of("nedostaje red", "[" + valid + "]"),
                Arguments.of("tekstualna ocjena", "[" + valid + ",{\"internshipId\":2,\"score\":\"0.5\",\"explanation\":\"ok\"}]"),
                Arguments.of("ocjena izvan raspona", "[" + valid + ",{\"internshipId\":2,\"score\":2,\"explanation\":\"ok\"}]"),
                Arguments.of("prazno obrazloženje", "[" + valid + ",{\"internshipId\":2,\"score\":0.5,\"explanation\":\"   \"}]")
        );
    }

    @Test
    void concurrentRequestIsRejectedAndGuardIsReleasedAfterFailure() throws Exception {
        page(0, List.of(summary(1)));
        when(browse.getStudentInternship(1)).thenReturn(detail(1));
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        when(gemini.evaluate(any(), anyList())).thenAnswer(call -> {
            entered.countDown();
            if (!release.await(5, TimeUnit.SECONDS)) throw new AssertionError("Obrada nije oslobođena");
            throw new RecommendationException(HttpStatus.SERVICE_UNAVAILABLE, "Simulirana greška");
        }).thenReturn(mapper.readTree("[{\"internshipId\":1,\"score\":0.8,\"explanation\":\"ok\"}]"));
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<?> first = executor.submit(() -> service.recommend(7));
            assertThat(entered.await(5, TimeUnit.SECONDS)).isTrue();
            assertThatThrownBy(() -> service.recommend(7)).isInstanceOf(RecommendationException.class)
                    .extracting(error -> ((RecommendationException) error).status()).isEqualTo(HttpStatus.CONFLICT);
            release.countDown();
            assertThatThrownBy(() -> first.get(5, TimeUnit.SECONDS)).isInstanceOf(ExecutionException.class)
                    .hasCauseInstanceOf(RecommendationException.class);
            assertThat(service.recommend(7)).hasSize(1);
        } finally {
            release.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void sendsRelevantCvWithoutProfileOrInternalIdentifiers() throws Exception {
        page(0, List.of(summary(1)));
        when(browse.getStudentInternship(1)).thenReturn(detail(1));
        when(gemini.evaluate(any(), anyList())).thenAnswer(call -> {
            String payload = mapper.writeValueAsString(Map.of("cv", call.getArgument(0), "internships", call.getArgument(1)));
            assertThat(payload).contains("Java", "Backend", "Softver", "Razvoj")
                    .doesNotContain("INDEX-PRIVATE", "PRIVATE-FIRST", "PRIVATE-LAST", "private@example.test",
                            "PRIVATE-PHONE", "PRIVATE-ADDRESS", "2000-01-01", "photoPath", "password", "accountId",
                            "987", "988", "989", "990");
            return mapper.readTree("[{\"internshipId\":1,\"score\":0.8,\"explanation\":\"ok\"}]");
        });
        assertThat(service.recommend(7)).hasSize(1);
    }

    private void page(int number, List<StudentInternshipSummary> items) {
        when(browse.listStudentInternships(null, null, null, number, 100))
                .thenReturn(new PageResponse<>(items, number, 100, items.size()));
    }
    private StudentInternshipSummary summary(long id) {
        return new StudentInternshipSummary(id, "Oglas " + id, 1, "Kompanija", DAY, DAY, DAY, List.of());
    }
    private StudentInternshipDetail detail(long id) {
        return new StudentInternshipDetail(id, "Oglas " + id, 1, "Kompanija", "Opis", DAY, DAY, DAY, null, null, List.of());
    }
}
