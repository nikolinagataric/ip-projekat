package ba.prakse.internship;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Ovdje držim podatke iz baze o kompanijskom oglasu i njegovom stanju.
record InternshipData(
        long internshipId,
        String title,
        String description,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        LocalDate applicationDeadline,
        String requirements,
        String restrictions,
        String status,
        LocalDateTime publishedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
