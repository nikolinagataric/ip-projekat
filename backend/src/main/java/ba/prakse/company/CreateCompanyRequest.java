package ba.prakse.company;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Ovdje primam podatke za novu kompaniju i njen korisnički nalog.
public record CreateCompanyRequest(
        @NotBlank @Size(max = 200) String companyName,
        @NotBlank @Size(max = 100) String username,
        @NotBlank @Size(min = 8) String password,
        Boolean active
) {
}
