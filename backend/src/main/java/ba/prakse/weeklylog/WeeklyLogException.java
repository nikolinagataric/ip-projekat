package ba.prakse.weeklylog;

import org.springframework.http.HttpStatus;

// Ovu grešku koristim kad sedmica ili realizacija ne dozvoljava traženu radnju.
public class WeeklyLogException extends RuntimeException {
    private final HttpStatus status;

    private WeeklyLogException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static WeeklyLogException invalid(String message) {
        return new WeeklyLogException(HttpStatus.BAD_REQUEST, message);
    }

    public static WeeklyLogException notFound(String message) {
        return new WeeklyLogException(HttpStatus.NOT_FOUND, message);
    }

    public static WeeklyLogException conflict(String message) {
        return new WeeklyLogException(HttpStatus.CONFLICT, message);
    }

    public HttpStatus status() {
        return status;
    }
}
