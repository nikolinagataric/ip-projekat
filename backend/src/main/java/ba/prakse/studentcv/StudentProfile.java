package ba.prakse.studentcv;

import java.time.LocalDate;

// Ovdje vraćam sačuvane lične podatke iz profila CV-a.
public record StudentProfile(
        String indexNumber,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        String address,
        LocalDate dateOfBirth
) {
}
