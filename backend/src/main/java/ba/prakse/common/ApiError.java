package ba.prakse.common;

// Ovdje je format poruke o grešci koju backend vraća klijentu.
public record ApiError(String error) {
}
