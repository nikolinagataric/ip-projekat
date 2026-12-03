package ba.prakse.internship;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

// Ovdje primam podatke iz forme za novi ili izmijenjeni nacrt oglasa.
public record InternshipRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank String description,
        @NotNull LocalDate periodStartDate,
        @NotNull LocalDate periodEndDate,
        @NotNull LocalDate applicationDeadline,
        String requirements,
        String restrictions,
        @NotEmpty List<@NotNull @Positive Long> technologyIds
) {
}
