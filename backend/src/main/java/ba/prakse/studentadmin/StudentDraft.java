package ba.prakse.studentadmin;

import java.time.LocalDate;

// Ovdje pripremam podatke studenta za provjeru i upis u bazu.
record StudentDraft(
        String username,
        String password,
        String indexNumber,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        String address,
        LocalDate dateOfBirth,
        boolean active
) {
}
