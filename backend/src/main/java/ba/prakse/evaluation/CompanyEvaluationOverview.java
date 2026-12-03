package ba.prakse.evaluation;

import java.time.LocalDate;

// Ovdje vraćam podatke koje kompanija vidi na obrascu svoje procjene.
public record CompanyEvaluationOverview(
        long placementId,
        String studentName,
        String companyName,
        String internshipTitle,
        LocalDate periodStartDate,
        LocalDate periodEndDate,
        EvaluationEntry companyEvaluation
) {
}
