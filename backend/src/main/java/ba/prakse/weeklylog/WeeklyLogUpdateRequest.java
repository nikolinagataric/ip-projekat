package ba.prakse.weeklylog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Ovdje primam novi sadržaj već postojećeg zapisa dnevnika.
public record WeeklyLogUpdateRequest(
        @NotBlank @Size(max = 10_000) String activities,
        @Size(max = 10_000) String learnings,
        @Size(max = 10_000) String obstacles) {
}
