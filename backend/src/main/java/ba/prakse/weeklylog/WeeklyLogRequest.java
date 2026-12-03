package ba.prakse.weeklylog;

import java.time.LocalDate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Ovdje primam sedmicu i tri tekstualna polja za novi zapis dnevnika.
public record WeeklyLogRequest(
        @NotNull LocalDate weekStartDate,
        @NotBlank @Size(max = 10_000) String activities,
        @Size(max = 10_000) String learnings,
        @Size(max = 10_000) String obstacles) {
}
