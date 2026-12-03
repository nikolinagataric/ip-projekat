package ba.prakse.studentadmin;

// Ovdje su podaci za jedan red u fakultetskoj listi studenata.
public record StudentSummary(
        long studentId,
        String username,
        String indexNumber,
        String firstName,
        String lastName,
        String email,
        boolean active
) {
}
