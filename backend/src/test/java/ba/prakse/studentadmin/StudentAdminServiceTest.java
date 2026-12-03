package ba.prakse.studentadmin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ba.prakse.studentcv.StudentPhotoService;
import jakarta.validation.Validation;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.dao.DuplicateKeyException;

class StudentAdminServiceTest {
    private StudentRepository repository;
    private PasswordEncoder encoder;
    private StudentPhotoService photoService;
    private StudentAdminService service;
    private StudentDetails details;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(StudentRepository.class);
        encoder = Mockito.mock(PasswordEncoder.class);
        photoService = Mockito.mock(StudentPhotoService.class);
        service = new StudentAdminService(repository, encoder,
                Validation.buildDefaultValidatorFactory().getValidator(), photoService);
        details = new StudentDetails(4, 7, "student.test", "2025/1", "Ana", "Anić",
                "ana@example.test", null, null, LocalDate.of(2000, 1, 1), true, false);
    }

    @Test
    void createsStudentAccountAndProfile() {
        when(encoder.encode("Lozinka123")).thenReturn("hash");
        when(repository.createAccount(any(), any(), any())).thenReturn(7L);
        when(repository.createStudent(anyLong(), any())).thenReturn(4L);
        when(repository.findById(4L)).thenReturn(Optional.of(details));

        StudentDetails result = service.create(create("student.test", "2025/1", "ana@example.test"));

        assertThat(result).isEqualTo(details);
        verify(repository).createAccount(any(), any(), any());
        verify(repository).createStudent(anyLong(), any());
    }

    @Test
    void updatesProfileWithoutChangingUsernameOrPassword() {
        when(repository.lockById(4L)).thenReturn(Optional.of(details));
        when(repository.update(anyLong(), any())).thenReturn(1);
        when(repository.findById(4L)).thenReturn(Optional.of(details));

        service.update(4L, new UpdateStudentRequest("2025/2", "Ana", "Nova", "nova@example.test",
                null, null, LocalDate.of(2000, 1, 1)));

        verify(repository).update(anyLong(), any());
        verify(encoder, never()).encode(any());
    }

    @Test
    void rejectsBirthDateOutsideDatabaseRangeBeforeCreatingAccount() {
        CreateStudentRequest request = new CreateStudentRequest("student.test", "Lozinka123", "2025/1",
                "Ana", "Anić", "ana@example.test", null, null, LocalDate.of(999, 12, 31), true);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(StudentAdminException.class)
                .hasMessageContaining("dateOfBirth");
        verify(repository, never()).createAccount(any(), any(), any());
    }

    @Test
    void rejectsDeletionWhenStudentHasApplication() {
        when(repository.lockById(4L)).thenReturn(Optional.of(details));
        when(repository.hasApplications(4L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(4L))
                .isInstanceOf(StudentAdminException.class)
                .hasMessageContaining("ne može biti obrisan");
        verify(repository, never()).delete(anyLong(), anyLong());
    }

    @Test
    void deletesCvProfileAccountAndSchedulesPhotoAfterSuccessfulDatabaseWork() {
        StudentDetails withPhoto = new StudentDetails(4, 7, "student.test", "2025/1", "Ana", "Anić",
                "ana@example.test", null, null, null, true, true);
        when(repository.lockById(4L)).thenReturn(Optional.of(withPhoto));
        when(repository.photoPath(4L)).thenReturn("00000000-0000-0000-0000-000000000001.png");

        service.delete(4L);

        verify(repository).delete(4L, 7L);
        verify(photoService).deleteStoredPhotoAfterCommit("00000000-0000-0000-0000-000000000001.png");
    }

    @Test
    void validatesWholeCsvAndRejectsDuplicateBeforeAnyWrite() {
        List<CreateStudentRequest> rows = List.of(
                create("student.test", "2025/1", "a@example.test"),
                create("STUDENT.TEST", "2025/2", "b@example.test"));

        assertThatThrownBy(() -> service.importStudents(rows))
                .isInstanceOf(StudentAdminException.class)
                .hasMessageContaining("Red 3")
                .hasMessageContaining("reda 2");
        verify(repository, never()).createAccount(any(), any(), any());
    }

    @Test
    void rejectsDatabaseDuplicateBeforeCsvWrites() {
        when(repository.conflict("student.test", "2025/1", "ana@example.test", null))
                .thenReturn("indexNumber");

        assertThatThrownBy(() -> service.importStudents(List.of(create(
                "student.test", "2025/1", "ana@example.test"))))
                .isInstanceOf(StudentAdminException.class)
                .hasMessageContaining("Red 2")
                .hasMessageContaining("indexNumber");
        verify(repository, never()).createAccount(any(), any(), any());
    }

    @Test
    void reportsConcurrentConflictDuringCsvWrite() {
        when(encoder.encode("Lozinka123")).thenReturn("hash");
        when(repository.createAccount(any(), any(), any()))
                .thenThrow(new DuplicateKeyException("concurrent unique conflict"));

        assertThatThrownBy(() -> service.importStudents(List.of(create(
                "student.test", "2025/1", "ana@example.test"))))
                .isInstanceOf(StudentAdminException.class)
                .hasMessageContaining("Uvoz je poništen")
                .hasMessageNotContaining("concurrent unique conflict");
    }

    private CreateStudentRequest create(String username, String index, String email) {
        return new CreateStudentRequest(username, "Lozinka123", index, "Ana", "Anić", email,
                null, null, LocalDate.of(2000, 1, 1), true);
    }
}
