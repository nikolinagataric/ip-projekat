package ba.prakse.evaluation;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Ovdje primam ocjenu i tekst fakultetske procjene.
public record FacultyEvaluationRequest(
        @NotNull @Min(5) @Max(10) Integer grade,
        @Size(max = 10000) String comment
) {
}
