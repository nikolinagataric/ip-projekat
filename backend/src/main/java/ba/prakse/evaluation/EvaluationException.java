package ba.prakse.evaluation;

import org.springframework.http.HttpStatus;

// Ovu grešku koristim kada čitanje ili upis procjene nije dozvoljen.
public class EvaluationException extends RuntimeException {
    private final HttpStatus status;

    private EvaluationException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static EvaluationException invalid(String message) {
        return new EvaluationException(HttpStatus.BAD_REQUEST, message);
    }

    public static EvaluationException notFound() {
        return new EvaluationException(HttpStatus.NOT_FOUND, "Realizacija nije pronađena.");
    }

    public static EvaluationException conflict(String message) {
        return new EvaluationException(HttpStatus.CONFLICT, message);
    }

    public HttpStatus status() {
        return status;
    }
}
