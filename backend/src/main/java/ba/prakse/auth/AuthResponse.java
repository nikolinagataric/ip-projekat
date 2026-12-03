package ba.prakse.auth;

// Ovdje su podaci o prijavljenom korisniku koje vraćam klijentu.
public record AuthResponse(
        long accountId,
        String username,
        AccountRole role,
        String displayName
) {
}
