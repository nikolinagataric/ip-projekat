package ba.prakse.recommendation;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import ba.prakse.common.PageResponse;
import ba.prakse.internship.InternshipBrowseService;
import ba.prakse.internship.StudentInternshipDetail;
import ba.prakse.internship.StudentInternshipSummary;
import ba.prakse.studentcv.StudentCvResponse;
import ba.prakse.studentcv.StudentCvService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RecommendationServiceTest {
    private final StudentCvService cv = mock(StudentCvService.class);
    private final InternshipBrowseService browse = mock(InternshipBrowseService.class);
    private final GeminiClient gemini = mock(GeminiClient.class);
    private final RecommendationService service = new RecommendationService(cv, browse,
            new RecommendationModels(gemini, mock(GroqClient.class), "gemini"), 10);
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setup() {
        when(cv.get(7)).thenReturn(new StudentCvResponse(null, List.of(), List.of(), List.of(), List.of(), false));
    }

    @Test
    void emptyCandidatesDoNotCallProvider() {
        when(browse.listStudentInternships(null, null, null, 0, 100))
                .thenReturn(new PageResponse<>(List.of(), 0, 100, 0));
        assertThat(service.recommend(7)).isEmpty();
        verifyNoInteractions(gemini);
    }

    @Test
    void rejectsUnknownAndDuplicateIds() throws Exception {
        var day = LocalDate.of(2026, 12, 1);
        var first = new StudentInternshipSummary(1, "A", 1, "C", day, day, day, List.of());
        var second = new StudentInternshipSummary(2, "B", 1, "C", day, day, day, List.of());
        when(browse.listStudentInternships(null, null, null, 0, 100))
                .thenReturn(new PageResponse<>(List.of(first, second), 0, 100, 2));
        when(browse.getStudentInternship(anyLong())).thenAnswer(call -> new StudentInternshipDetail(
                call.getArgument(0), "A", 1, "C", "Opis", day, day, day, null, null, List.of()));
        for (String json : List.of(
                "[{\"internshipId\":1,\"score\":0.5,\"explanation\":\"x\"},{\"internshipId\":1,\"score\":0.4,\"explanation\":\"x\"}]",
                "[{\"internshipId\":1,\"score\":0.5,\"explanation\":\"x\"},{\"internshipId\":3,\"score\":0.4,\"explanation\":\"x\"}]",
                "[{\"internshipId\":1,\"score\":2,\"explanation\":\"x\"}]")) {
            when(gemini.evaluate(any(), anyList())).thenReturn(mapper.readTree(json));
            assertThatThrownBy(() -> service.recommend(7)).isInstanceOf(RecommendationException.class);
        }
    }
}
