package ba.prakse.studentcv;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.dao.DuplicateKeyException;

class StudentCvServiceTest {

    private static final long ACCOUNT_ID = 12L;
    private static final long STUDENT_ID = 34L;

    private StudentCvRepository repository;
    private StudentCvService service;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(StudentCvRepository.class);
        when(repository.findStudentIdByAccountId(ACCOUNT_ID)).thenReturn(Optional.of(STUDENT_ID));
        service = new StudentCvService(
                repository,
                Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), ZoneId.of("Europe/Sarajevo")),
                10000
        );
    }

    @Test
    void rejectsFutureDateOfBirthBeforeProfileUpdate() {
        StudentProfileRequest request = new StudentProfileRequest(
                "Ana", "Anić", "ana@example.test", null, null, LocalDate.of(2026, 11, 16)
        );

        assertThatThrownBy(() -> service.updateProfile(ACCOUNT_ID, request))
                .isInstanceOf(InvalidStudentCvRequestException.class);

        verify(repository, never()).updateProfile(any(Long.class), any(StudentProfileInput.class));
    }

    @Test
    void rejectsQualificationWithEndBeforeStart() {
        StudentQualificationRequest request = new StudentQualificationRequest(
                "EDUCATION", "ETF", "Računarstvo", LocalDate.of(2025, 10, 1), LocalDate.of(2025, 9, 30), null
        );

        assertThatThrownBy(() -> service.createQualification(ACCOUNT_ID, request))
                .isInstanceOf(InvalidStudentCvRequestException.class);

        verify(repository, never()).createQualification(any(Long.class), any(QualificationInput.class));
    }

    @Test
    void rejectsQualificationDateOutsideDatabaseRangeBeforeInsert() {
        StudentQualificationRequest request = new StudentQualificationRequest(
                "EDUCATION", "ETF", "Računarstvo", LocalDate.of(2025, 10, 1), LocalDate.of(10000, 1, 1), null
        );

        assertThatThrownBy(() -> service.createQualification(ACCOUNT_ID, request))
                .isInstanceOf(InvalidStudentCvRequestException.class);
        verify(repository, never()).createQualification(any(Long.class), any(QualificationInput.class));
    }

    @Test
    void updateSkillUsesStudentScopedQueryAndReturnsNotFoundWhenNothingChanges() {
        when(repository.updateSkill(eq(STUDENT_ID), eq(77L), any(SkillInput.class))).thenReturn(0);

        assertThatThrownBy(() -> service.updateSkill(ACCOUNT_ID, 77L, new StudentSkillRequest("Java", null)))
                .isInstanceOf(StudentCvNotFoundException.class);

        verify(repository).updateSkill(eq(STUDENT_ID), eq(77L), any(SkillInput.class));
    }

    @Test
    void translatesUniqueInterestConstraintToConflict() {
        when(repository.createInterest(eq(STUDENT_ID), any(InterestInput.class)))
                .thenThrow(new DuplicateKeyException("duplicate"));

        assertThatThrownBy(() -> service.createInterest(ACCOUNT_ID, new StudentInterestRequest("Robotika")))
                .isInstanceOf(StudentCvConflictException.class)
                .hasMessage("Interesovanje već postoji u CV-u.");
    }
}
