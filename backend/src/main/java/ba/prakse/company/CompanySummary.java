package ba.prakse.company;

// Ovdje su podaci o kompaniji koje vraćam fakultetskoj aplikaciji.
public record CompanySummary(
        long companyId,
        String companyName,
        String username,
        boolean active
) {
}
