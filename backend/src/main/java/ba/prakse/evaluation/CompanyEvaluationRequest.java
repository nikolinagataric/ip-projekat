package ba.prakse.evaluation;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Ovdje primam ocjenu i tekst kompanijske procjene.
public record CompanyEvaluationRequest(
        @NotNull @Min(1) @Max(5) Integer grade,
        @NotBlank @Size(max = 10000) String comment
) {
}
