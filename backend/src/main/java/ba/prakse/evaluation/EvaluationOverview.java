package ba.prakse.evaluation;

import java.time.LocalDate;

// Ovdje vraćam pregled realizacije i dvije odvojene procjene.
public record EvaluationOverview(
        long placementId,
        String studentName,
        String companyName,
        String internshipTitle,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        EvaluationEntry companyEvaluation,
        EvaluationEntry facultyEvaluation
) {
}
