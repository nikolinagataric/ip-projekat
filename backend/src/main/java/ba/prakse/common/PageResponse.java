package ba.prakse.common;

import java.util.List;

// Ovdje uz rezultate vraćam podatke potrebne za straničenje.
public record PageResponse<T>(
        List<T> items,
        int page,
        int size,
        long total
) {
}
