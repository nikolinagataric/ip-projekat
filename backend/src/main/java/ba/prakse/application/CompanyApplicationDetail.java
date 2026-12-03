package ba.prakse.application;

import ba.prakse.studentcv.StudentCvResponse;

// Ovdje vraćam podatke za detalj kandidata, uključujući CV i realizaciju ako postoji.
public record CompanyApplicationDetail(
        CompanyApplicationSummary application,
        StudentCvResponse cv
) {
}
