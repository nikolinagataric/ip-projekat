package ba.prakse.application;

// Ovu grešku koristim kad stanje prijave ili postojeći zapis sprečava radnju.
public class ApplicationConflictException extends RuntimeException {
    public ApplicationConflictException(String message) {
        super(message);
    }
}
