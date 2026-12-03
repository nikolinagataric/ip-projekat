package ba.prakse.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ba.prakse.studentcv.StudentCvPdfService;
import ba.prakse.studentcv.StudentCvService;
import ba.prakse.studentcv.StudentPhotoService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.dao.DuplicateKeyException;

class InternshipApplicationServiceTest {

    private static final long ACCOUNT_ID = 12L;
    private static final long STUDENT_ID = 34L;
    private InternshipApplicationRepository repository;
    private InternshipApplicationService service;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(InternshipApplicationRepository.class);
        when(repository.findStudentId(ACCOUNT_ID)).thenReturn(Optional.of(STUDENT_ID));
        service = new InternshipApplicationService(
                repository,
                Mockito.mock(StudentCvService.class),
                Mockito.mock(StudentPhotoService.class),
                Mockito.mock(StudentCvPdfService.class),
                Clock.fixed(Instant.parse("2026-11-03T22:30:00Z"), ZoneId.of("Europe/Sarajevo"))
        );
    }

    @Test
    void acceptsDeadlineOnCurrentSarajevoDate() {
        when(repository.lockAvailableInternship(99L, LocalDate.of(2026, 11, 3))).thenReturn(Optional.of(99L));
        when(repository.create(eq(99L), eq(STUDENT_ID), any())).thenReturn(44L);
        when(repository.findStudentDetail(ACCOUNT_ID, 44L)).thenReturn(Optional.of(row("PENDING")));

        service.apply(ACCOUNT_ID, 99L);

        verify(repository).lockAvailableInternship(99L, LocalDate.of(2026, 11, 3));
    }

    @Test
    void unavailableInternshipNeverCreatesApplication() {
        when(repository.lockAvailableInternship(99L, LocalDate.of(2026, 11, 3))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.apply(ACCOUNT_ID, 99L)).isInstanceOf(ApplicationNotFoundException.class);

        verify(repository, never()).create(anyLong(), anyLong(), any());
    }

    @Test
    void translatesConcurrentDuplicateToReadableConflict() {
        when(repository.lockAvailableInternship(anyLong(), any())).thenReturn(Optional.of(99L));
        when(repository.create(eq(99L), eq(STUDENT_ID), any())).thenThrow(new DuplicateKeyException("duplicate"));

        assertThatThrownBy(() -> service.apply(ACCOUNT_ID, 99L))
                .isInstanceOf(ApplicationConflictException.class)
                .hasMessage("Već ste prijavljeni na ovaj oglas.");
    }

    @Test
    void rejectedApplicationDoesNotCreatePlacement() {
        when(repository.findCompanyIdByAccountId(ACCOUNT_ID)).thenReturn(Optional.of(7L));
        when(repository.findCompanyInternshipId(7L, 44L)).thenReturn(Optional.of(99L));
        when(repository.lockCompanyInternship(7L, 99L)).thenReturn(true);
        when(repository.lockCompanyApplication(44L, 99L)).thenReturn(Optional.of(row("PENDING")));
        when(repository.findCompanyDetail(7L, 44L)).thenReturn(Optional.of(row("REJECTED")));
        when(Mockito.mock(StudentCvService.class).get(anyLong())).thenReturn(null);

        service.decide(ACCOUNT_ID, 44L, new ApplicationDecisionRequest("REJECTED"));

        verify(repository, never()).createPlacement(anyLong(), any());
    }

    private ApplicationRow row(String status) {
        return new ApplicationRow(44L, 99L, ACCOUNT_ID, "Backend praksa", "Primjer", "Ana", "Anić", "1/23",
                status, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), null, null, null, null);
    }
}
