package ba.prakse.internship;

// Ovu grešku koristim kad trenutno stanje oglasa sprečava traženu radnju.
public class InternshipConflictException extends RuntimeException {

    public InternshipConflictException(String message) {
        super(message);
    }
}
