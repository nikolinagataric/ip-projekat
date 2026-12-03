package ba.prakse.internship;

// Ovu grešku koristim kada oglas ne ispunjava uslove za unos ili objavu.
public class InvalidInternshipRequestException extends RuntimeException {
    public InvalidInternshipRequestException() {
        this("Neispravni podaci oglasa.");
    }

    public InvalidInternshipRequestException(String message) {
        super(message);
    }
}
