package ba.prakse.evaluation;

import java.time.LocalDate;

// Ovdje su podaci o realizaciji uz koju se čitaju ili upisuju procjene.
record EvaluationPlacement(
        long placementId,
        String studentName,
        String companyName,
        String internshipTitle,
        LocalDate periodStartDate,
        LocalDate periodEndDate
) {
}
