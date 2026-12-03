package ba.prakse.common;

import java.time.LocalDate;

// Ovdje provjeravam da li se datum može sigurno sačuvati u MySQL DATE koloni.
public final class DatabaseDate {
    private DatabaseDate() {
    }

    public static boolean isSupported(LocalDate date) {
        return date.getYear() >= 1000 && date.getYear() <= 9999;
    }
}
