package ba.prakse.weeklylog;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Ovdje vraćam sačuvani zapis dnevnika za jednu sedmicu.
public record WeeklyLogSummary(long weeklyLogId, LocalDate weekStartDate, String activities, String learnings,
        String obstacles, LocalDateTime createdAt, LocalDateTime updatedAt) {
}
