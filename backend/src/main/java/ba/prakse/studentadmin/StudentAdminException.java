package ba.prakse.studentadmin;

import org.springframework.http.HttpStatus;

// Ovu grešku koristim kada fakultetska radnja nad studentom ili CSV uvoz ne mogu da se završe.
public class StudentAdminException extends RuntimeException {
    private final HttpStatus status;

    StudentAdminException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
