package ba.prakse.internship;

import java.time.LocalDate;
import java.util.List;

// Ovdje su podaci o oglasu pripremljeni za upis u bazu.
record InternshipInput(
        String title,
        String description,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        LocalDate applicationDeadline,
        String requirements,
        String restrictions,
        List<Long> technologyIds
) {
}
