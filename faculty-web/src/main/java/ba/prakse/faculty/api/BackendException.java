package ba.prakse.faculty.api;

// Ovdje čuvam status i poruku greške koju je backend vratio fakultetskom portalu.
public class BackendException extends Exception {
    private final int statusCode;
    public BackendException(int statusCode, String message) { super(message); this.statusCode = statusCode; }
    public int getStatusCode() { return statusCode; }
}
