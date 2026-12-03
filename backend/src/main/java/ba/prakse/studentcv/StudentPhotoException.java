package ba.prakse.studentcv;

import org.springframework.http.HttpStatus;

// Ovu grešku koristim kad fotografija ne prolazi provjeru ili nije dostupna.
public class StudentPhotoException extends RuntimeException {

    private final HttpStatus status;

    public StudentPhotoException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
