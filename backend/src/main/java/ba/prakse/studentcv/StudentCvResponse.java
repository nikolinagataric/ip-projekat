package ba.prakse.studentcv;

import java.util.List;

// Ovdje vraćam kompletan CV s profilom i listama stavki.
public record StudentCvResponse(
        StudentProfile profile,
        List<StudentQualification> qualifications,
        List<StudentExperience> experiences,
        List<StudentSkill> skills,
        List<StudentInterest> interests,
        boolean hasPhoto
) {
}
