package ba.prakse.internship;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class InternshipBrowseServiceTest {

    private static final ZoneId SARAJEVO = ZoneId.of("Europe/Sarajevo");
    private static final LocalDate DEADLINE = LocalDate.of(2026, 11, 3);

    @Test
    void studentListingUsesSarajevoDateAcrossMidnight() {
        assertThat(totalFor(Instant.parse("2026-11-03T22:59:59Z"))).isEqualTo(1);
        assertThat(totalFor(Instant.parse("2026-11-03T23:00:01Z"))).isZero();
    }

    private long totalFor(Instant instant) {
        InternshipRepository repository = Mockito.mock(InternshipRepository.class);
        when(repository.countStudentInternships(isNull(), isNull(), isNull(), any(LocalDate.class)))
                .thenAnswer(invocation -> DEADLINE.equals(invocation.getArgument(3)) ? 1L : 0L);
        when(repository.findStudentPage(
                isNull(),
                isNull(),
                isNull(),
                any(LocalDate.class),
                anyInt(),
                anyLong()
        )).thenReturn(List.of());

        InternshipBrowseService service = new InternshipBrowseService(
                repository,
                Clock.fixed(instant, SARAJEVO)
        );
        return service.listStudentInternships(null, null, null, 0, 20).total();
    }
}
