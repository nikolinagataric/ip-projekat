package ba.prakse.weeklylog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import ba.prakse.auth.AccountPrincipal;
import ba.prakse.auth.AccountRole;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;

class WeeklyLogControllerTest {
    private static final long ACCOUNT_ID = 17L;
    private static final long PLACEMENT_ID = 31L;

    private WeeklyLogRepository repository;
    private WeeklyLogController controller;
    private AccountPrincipal student;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(WeeklyLogRepository.class);
        controller = new WeeklyLogController(repository);
        student = new AccountPrincipal(ACCOUNT_ID, "student", "hash", AccountRole.STUDENT, true);
        when(repository.placement(ACCOUNT_ID, PLACEMENT_ID, "STUDENT"))
                .thenReturn(Optional.of(placement(LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 25))));
    }

    @Test
    void acceptsInitialAndFinalPartialWeeksAndNormalizesOptionalText() {
        controller.create(student, PLACEMENT_ID,
                new WeeklyLogRequest(LocalDate.of(2026, 11, 9), " Aktivnosti ", " ", " Prepreka "));
        controller.create(student, PLACEMENT_ID,
                new WeeklyLogRequest(LocalDate.of(2026, 11, 23), "Aktivnosti", null, null));

        ArgumentCaptor<WeeklyLogRequest> request = ArgumentCaptor.forClass(WeeklyLogRequest.class);
        verify(repository, Mockito.times(2)).create(eq(PLACEMENT_ID), request.capture(), any());
        assertThat(request.getAllValues().get(0).learnings()).isNull();
        assertThat(request.getAllValues().get(0).obstacles()).isEqualTo("Prepreka");
    }

    @Test
    void acceptsPracticeContainedInOneWeekButRejectsOtherWeeksAndNonMonday() {
        when(repository.placement(ACCOUNT_ID, PLACEMENT_ID, "STUDENT"))
                .thenReturn(Optional.of(placement(LocalDate.of(2026, 11, 11), LocalDate.of(2026, 11, 12))));

        controller.create(student, PLACEMENT_ID,
                new WeeklyLogRequest(LocalDate.of(2026, 11, 9), "Aktivnosti", null, null));

        assertThatThrownBy(() -> controller.create(student, PLACEMENT_ID,
                new WeeklyLogRequest(LocalDate.of(2026, 11, 10), "Aktivnosti", null, null)))
                .extracting(error -> ((WeeklyLogException) error).status())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThatThrownBy(() -> controller.create(student, PLACEMENT_ID,
                new WeeklyLogRequest(LocalDate.of(2026, 11, 16), "Aktivnosti", null, null)))
                .extracting(error -> ((WeeklyLogException) error).status())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void returnsConflictForConcurrentDuplicateAndNotFoundForForeignUpdate() {
        Mockito.doThrow(new DuplicateKeyException("duplicate")).when(repository)
                .create(eq(PLACEMENT_ID), any(), any());

        assertThatThrownBy(() -> controller.create(student, PLACEMENT_ID,
                new WeeklyLogRequest(LocalDate.of(2026, 11, 16), "Aktivnosti", null, null)))
                .extracting(error -> ((WeeklyLogException) error).status())
                .isEqualTo(HttpStatus.CONFLICT);

        when(repository.update(eq(ACCOUNT_ID), eq(99L), any(), any())).thenReturn(0);
        assertThatThrownBy(() -> controller.update(student, 99L,
                new WeeklyLogUpdateRequest("Aktivnosti", null, null)))
                .extracting(error -> ((WeeklyLogException) error).status())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void rejectsDateOutsidePlacementWithoutDateArithmeticOverflow() {
        LocalDate farFutureMonday = LocalDate.MAX.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        assertThatThrownBy(() -> controller.create(student, PLACEMENT_ID,
                new WeeklyLogRequest(farFutureMonday, "Aktivnosti", null, null)))
                .isInstanceOf(WeeklyLogException.class)
                .extracting(error -> ((WeeklyLogException) error).status())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        verify(repository, never()).create(eq(PLACEMENT_ID), any(), any());
    }

    private PlacementSummary placement(LocalDate start, LocalDate end) {
        return new PlacementSummary(PLACEMENT_ID, "Student", "Kompanija", "Oglas", start, end);
    }
}
