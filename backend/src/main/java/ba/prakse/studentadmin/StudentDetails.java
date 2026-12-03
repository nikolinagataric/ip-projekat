package ba.prakse.studentadmin;

import java.time.LocalDate;

// Ovdje vraćam podatke za fakultetski detalj studentskog naloga.
public record StudentDetails(
        long studentId,
        long accountId,
        String username,
        String indexNumber,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        String address,
        LocalDate dateOfBirth,
        boolean active,
        boolean hasPhoto
) {
}
