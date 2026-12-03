package ba.prakse.evaluation;

import java.time.LocalDateTime;

// Ovdje držim jedan upis procjene za prikaz.
public record EvaluationEntry(
        int grade,
        String comment,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
