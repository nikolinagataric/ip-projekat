package ba.prakse.recommendation;

import org.springframework.http.HttpStatus;

// Ovu grešku koristim kad preporuke ne mogu da se izračunaju ili je obrada već pokrenuta.
public class RecommendationException extends RuntimeException {
    private final HttpStatus status;
    public RecommendationException(HttpStatus status, String message) { super(message); this.status = status; }
    public HttpStatus status() { return status; }
}
