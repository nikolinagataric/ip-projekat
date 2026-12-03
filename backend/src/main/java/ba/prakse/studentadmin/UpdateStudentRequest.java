package ba.prakse.studentadmin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

// Ovdje primam podatke iz fakultetske forme za izmjenu studenta.
public record UpdateStudentRequest(
        @NotBlank @Size(max = 30) String indexNumber,
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Email @Size(max = 254) String email,
        @Size(max = 50) String phoneNumber,
        @Size(max = 300) String address,
        @Past LocalDate dateOfBirth
) {
}
