package ba.prakse.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class EvaluationServiceTest {
    private static final long ACCOUNT_ID = 12L;
    private static final long PLACEMENT_ID = 34L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 16, 12, 0);

    private EvaluationRepository repository;
    private EvaluationService service;
    private EvaluationPlacement finishedPlacement;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(EvaluationRepository.class);
        service = new EvaluationService(
                repository,
                Clock.fixed(Instant.parse("2026-11-16T12:00:00Z"), ZoneId.of("Europe/Sarajevo")));
        finishedPlacement = new EvaluationPlacement(
                PLACEMENT_ID,
                "Ana Anić",
                "Primjer d.o.o.",
                "Backend praksa",
                LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 11, 15));
    }

    @Test
    void savesCompanyEvaluationAfterPlacementAndTrimsComment() {
        when(repository.placement(ACCOUNT_ID, PLACEMENT_ID, "COMPANY"))
                .thenReturn(Optional.of(finishedPlacement));
        when(repository.overview(finishedPlacement)).thenReturn(overview(null, null));

        service.saveCompany(ACCOUNT_ID, PLACEMENT_ID, new CompanyEvaluationRequest(5, "  Odličan rad.  "));

        verify(repository).saveCompany(PLACEMENT_ID, 5, "Odličan rad.", NOW);
    }

    @Test
    void savesFacultyEvaluationWithoutCompanyDependencyAndNormalizesBlankComment() {
        when(repository.placement(ACCOUNT_ID, PLACEMENT_ID, "FACULTY"))
                .thenReturn(Optional.of(finishedPlacement));
        when(repository.overview(finishedPlacement)).thenReturn(overview(null, null));

        service.saveFaculty(ACCOUNT_ID, PLACEMENT_ID, new FacultyEvaluationRequest(10, "   "));

        verify(repository).saveFaculty(PLACEMENT_ID, 10, null, NOW);
    }

    @Test
    void rejectsEvaluationUntilDayAfterPlacementEnds() {
        EvaluationPlacement activePlacement = new EvaluationPlacement(
                PLACEMENT_ID,
                "Ana Anić",
                "Primjer d.o.o.",
                "Backend praksa",
                LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 11, 16));
        when(repository.placement(ACCOUNT_ID, PLACEMENT_ID, "COMPANY"))
                .thenReturn(Optional.of(activePlacement));

        assertThatThrownBy(() -> service.saveCompany(
                ACCOUNT_ID, PLACEMENT_ID, new CompanyEvaluationRequest(4, "Dobar rad.")))
                .isInstanceOf(EvaluationException.class)
                .hasMessage("Završna procjena je dostupna nakon završetka prakse.");
    }

    @Test
    void hidesFacultyEvaluationFromCompanyResponse() {
        EvaluationEntry company = entry(4, "Dobro.");
        EvaluationEntry faculty = entry(9, "Uspješno.");
        when(repository.placement(ACCOUNT_ID, PLACEMENT_ID, "COMPANY"))
                .thenReturn(Optional.of(finishedPlacement));
        when(repository.overview(finishedPlacement)).thenReturn(overview(company, faculty));

        CompanyEvaluationOverview result = service.company(ACCOUNT_ID, PLACEMENT_ID);

        assertThat(result.companyEvaluation()).isEqualTo(company);
    }

    @Test
    void returnsNotFoundForPlacementOutsideOwnership() {
        when(repository.placement(ACCOUNT_ID, PLACEMENT_ID, "COMPANY")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.company(ACCOUNT_ID, PLACEMENT_ID))
                .isInstanceOf(EvaluationException.class)
                .hasMessage("Realizacija nije pronađena.");
    }

    private EvaluationOverview overview(EvaluationEntry company, EvaluationEntry faculty) {
        return new EvaluationOverview(
                PLACEMENT_ID,
                finishedPlacement.studentName(),
                finishedPlacement.companyName(),
                finishedPlacement.internshipTitle(),
                finishedPlacement.periodStartDate(),
                finishedPlacement.periodEndDate(),
                company,
                faculty);
    }

    private EvaluationEntry entry(int grade, String comment) {
        return new EvaluationEntry(grade, comment, NOW.minusDays(1), NOW);
    }
}
