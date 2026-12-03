package ba.prakse.internship;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ba.prakse.technology.TechnologySummary;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InternshipDatesTest {
    private static final long ACCOUNT_ID = 12L;
    private static final long COMPANY_ID = 7L;
    private static final long INTERNSHIP_ID = 99L;
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 27);
    private static final List<TechnologySummary> TECHNOLOGIES = List.of(new TechnologySummary(1L, "Java"));
    private final InternshipRepository repository = mock(InternshipRepository.class);
    private final InternshipService service = new InternshipService(repository,
            Clock.fixed(Instant.parse("2026-11-26T23:30:00Z"), ZoneId.of("Europe/Sarajevo")), 10000);

    @BeforeEach
    void findCompany() {
        when(repository.findCompanyIdByAccountId(ACCOUNT_ID)).thenReturn(Optional.of(COMPANY_ID));
    }

    @Test
    void rejectsEndBeforeStartAndDeadlineAfterStartBeforeCreatingDraft() {
        assertThatThrownBy(() -> service.create(ACCOUNT_ID,
                request(TODAY, TODAY.minusDays(1), TODAY)))
                .isInstanceOf(InvalidInternshipRequestException.class)
                .hasMessageContaining("Kraj prakse");
        assertThatThrownBy(() -> service.create(ACCOUNT_ID,
                request(TODAY, TODAY.plusDays(7), TODAY.plusDays(1))))
                .isInstanceOf(InvalidInternshipRequestException.class)
                .hasMessageContaining("poslije početka");

        verify(repository, never()).create(anyLong(), any(), any());
    }

    @Test
    void rejectsUnsupportedDatabaseDateBeforeCreatingDraft() {
        assertThatThrownBy(() -> service.create(ACCOUNT_ID,
                request(TODAY, TODAY.plusDays(7), LocalDate.of(999, 12, 31))))
                .isInstanceOf(InvalidInternshipRequestException.class)
                .hasMessageContaining("ispravne datume");

        verify(repository, never()).create(anyLong(), any(), any());
    }

    @Test
    void rejectsExpiredDraftEvenWhenItIsStillYesterdayInUtc() {
        LocalDate yesterday = TODAY.minusDays(1);
        existing("DRAFT", yesterday, yesterday, yesterday);

        assertThatThrownBy(() -> service.publish(ACCOUNT_ID, INTERNSHIP_ID))
                .isInstanceOf(InvalidInternshipRequestException.class)
                .hasMessageContaining("Rok prijave je istekao");

        verify(repository, never()).publish(anyLong(), any());
    }

    @Test
    void permitsTodayAsDeadlineAndStart() {
        existing("DRAFT", TODAY, TODAY.plusDays(7), TODAY);
        when(repository.findTechnologies(INTERNSHIP_ID)).thenReturn(TECHNOLOGIES);
        returnsDetail("PUBLISHED", TODAY, TODAY.plusDays(7), TODAY);

        service.publish(ACCOUNT_ID, INTERNSHIP_ID);

        verify(repository).publish(eq(INTERNSHIP_ID), any());
    }

    @Test
    void rejectsMovingPublishedDeadlineBackIntoThePast() {
        existing("PUBLISHED", TODAY.plusDays(7), TODAY.plusDays(10), TODAY);
        when(repository.countExistingTechnologies(List.of(1L))).thenReturn(1L);

        assertThatThrownBy(() -> service.update(ACCOUNT_ID, INTERNSHIP_ID,
                request(TODAY.plusDays(7), TODAY.plusDays(10), TODAY.minusDays(1))))
                .isInstanceOf(InvalidInternshipRequestException.class)
                .hasMessageContaining("Rok prijave je istekao");

        verify(repository, never()).update(anyLong(), any(), any());
    }

    @Test
    void preservesEditingTextWithAnUnchangedHistoricalSchedule() {
        LocalDate start = TODAY.minusDays(14);
        LocalDate end = TODAY.minusDays(7);
        existing("PUBLISHED", start, end, start);
        when(repository.countExistingTechnologies(List.of(1L))).thenReturn(1L);
        returnsDetail("PUBLISHED", start, end, start);

        service.update(ACCOUNT_ID, INTERNSHIP_ID, request(start, end, start));

        verify(repository).update(eq(INTERNSHIP_ID), any(), any());
    }

    @Test
    void rejectsMovingPeriodAfterAPlacementExists() {
        LocalDate end = TODAY.plusDays(7);
        existing("PUBLISHED", TODAY, end, TODAY);
        when(repository.countExistingTechnologies(List.of(1L))).thenReturn(1L);
        when(repository.hasPlacement(INTERNSHIP_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.update(ACCOUNT_ID, INTERNSHIP_ID,
                request(TODAY, end.plusDays(1), TODAY)))
                .isInstanceOf(InternshipConflictException.class)
                .hasMessageContaining("postoji realizacija");

        verify(repository, never()).update(anyLong(), any(), any());
    }

    private InternshipRequest request(LocalDate start, LocalDate end, LocalDate deadline) {
        return new InternshipRequest("Praksa", "Izmijenjen opis", start, end, deadline, null, null, List.of(1L));
    }

    private void existing(String status, LocalDate start, LocalDate end, LocalDate deadline) {
        when(repository.findOwnForUpdate(COMPANY_ID, INTERNSHIP_ID)).thenReturn(Optional.of(
                new InternshipData(INTERNSHIP_ID, "Praksa", "Opis", start, end, deadline,
                        null, null, status, null, null, null)));
    }

    private void returnsDetail(String status, LocalDate start, LocalDate end, LocalDate deadline) {
        when(repository.findOwnDetail(COMPANY_ID, INTERNSHIP_ID)).thenReturn(Optional.of(
                new InternshipDetail(INTERNSHIP_ID, "Praksa", "Opis", start, end, deadline,
                        null, null, status, null, null, null, TECHNOLOGIES)));
    }
}
