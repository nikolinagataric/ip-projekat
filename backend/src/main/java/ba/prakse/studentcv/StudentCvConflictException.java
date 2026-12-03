package ba.prakse.studentcv;

// Ovu grešku koristim kada bi izmjena CV-a napravila duplikat ili konflikt podataka.
public class StudentCvConflictException extends RuntimeException {

    public StudentCvConflictException(String message) {
        super(message);
    }
}
