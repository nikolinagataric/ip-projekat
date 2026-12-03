package ba.prakse.studentcv;

import java.time.LocalDate;

// Ovdje su provjereni lični podaci za izmjenu profila CV-a.
record StudentProfileInput(
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        String address,
        LocalDate dateOfBirth
) {
}

// Ovdje su podaci kvalifikacije pripremljeni za upis u bazu.
record QualificationInput(
        String qualificationType,
        String institutionName,
        String title,
        LocalDate startDate,
        LocalDate endDate,
        String description
) {
}

// Ovdje su podaci iskustva pripremljeni za upis u bazu.
record ExperienceInput(
        String experienceType,
        String organizationName,
        String positionTitle,
        LocalDate startDate,
        LocalDate endDate,
        String description
) {
}

// Ovdje su naziv vještine i nivo znanja pripremljeni za upis u bazu.
record SkillInput(String skillName, String proficiencyLevel) {
}

// Ovdje je naziv interesovanja pripremljen za upis u bazu.
record InterestInput(String interestName) {
}
