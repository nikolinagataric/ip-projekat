package ba.prakse.company;

import jakarta.validation.constraints.NotNull;

// Ovdje primam željeno stanje aktivnosti kompanije.
public record ActivationRequest(@NotNull Boolean active) {
}
