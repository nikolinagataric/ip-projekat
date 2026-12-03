package ba.prakse.studentadmin;

import jakarta.validation.constraints.NotNull;

// Ovdje primam željeno stanje aktivnosti studentskog naloga.
public record ActivationRequest(@NotNull Boolean active) {
}
