package ba.prakse.studentcv;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonAnySetter;

// Ovdje primam podatke koje student mijenja u profilu CV-a.
public record StudentProfileRequest(
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        String address,
        LocalDate dateOfBirth
) {

    @JsonAnySetter
    public void rejectUnknownProperty(String name, Object value) {
        throw new IllegalArgumentException("Nepoznato polje: " + name);
    }
}
