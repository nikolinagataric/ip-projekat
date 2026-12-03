package ba.prakse.studentcv;

import ba.prakse.common.DatabaseDate;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Ovdje sastavljam CV i provjeravam podatke prije čuvanja profila ili pojedinačne stavke.
@Service
public class StudentCvService {

    private static final Set<String> QUALIFICATION_TYPES = Set.of("EDUCATION", "TRAINING");
    private static final Set<String> EXPERIENCE_TYPES = Set.of("WORK", "INTERNSHIP");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final StudentCvRepository studentCvRepository;
    private final Clock cvClock;
    private final int textMaxLength;

    public StudentCvService(
            StudentCvRepository studentCvRepository,
            Clock cvClock,
            @Value("${app.student-cv.text-max-length:10000}") int textMaxLength
    ) {
        this.studentCvRepository = studentCvRepository;
        this.cvClock = cvClock;
        this.textMaxLength = textMaxLength;
    }

    public StudentCvResponse get(long accountId) {
        long studentId = studentIdFor(accountId);
        return new StudentCvResponse(
                studentCvRepository.findProfile(studentId).orElseThrow(StudentCvNotFoundException::new),
                studentCvRepository.findQualifications(studentId),
                studentCvRepository.findExperiences(studentId),
                studentCvRepository.findSkills(studentId),
                studentCvRepository.findInterests(studentId),
                studentCvRepository.findPhotoReferenceByAccountId(accountId)
                        .map(reference -> reference.photoPath() != null)
                        .orElse(false)
        );
    }

    @Transactional
    public StudentProfile updateProfile(long accountId, StudentProfileRequest request) {
        long studentId = studentIdFor(accountId);
        StudentProfileInput input = normalizeProfile(request);
        try {
            if (studentCvRepository.updateProfile(studentId, input) != 1) {
                throw new StudentCvNotFoundException();
            }
        } catch (DuplicateKeyException exception) {
            throw new StudentCvConflictException("Email adresa je već zauzeta.");
        }
        return studentCvRepository.findProfile(studentId).orElseThrow(StudentCvNotFoundException::new);
    }

    @Transactional
    public StudentQualification createQualification(long accountId, StudentQualificationRequest request) {
        long studentId = studentIdFor(accountId);
        long qualificationId = studentCvRepository.createQualification(studentId, normalizeQualification(request));
        return studentCvRepository.findQualification(studentId, qualificationId)
                .orElseThrow(StudentCvNotFoundException::new);
    }

    @Transactional
    public StudentQualification updateQualification(
            long accountId,
            long qualificationId,
            StudentQualificationRequest request
    ) {
        long studentId = studentIdFor(accountId);
        if (studentCvRepository.updateQualification(studentId, qualificationId, normalizeQualification(request)) != 1) {
            throw new StudentCvNotFoundException();
        }
        return studentCvRepository.findQualification(studentId, qualificationId)
                .orElseThrow(StudentCvNotFoundException::new);
    }

    @Transactional
    public void deleteQualification(long accountId, long qualificationId) {
        if (studentCvRepository.deleteQualification(studentIdFor(accountId), qualificationId) != 1) {
            throw new StudentCvNotFoundException();
        }
    }

    @Transactional
    public StudentExperience createExperience(long accountId, StudentExperienceRequest request) {
        long studentId = studentIdFor(accountId);
        long experienceId = studentCvRepository.createExperience(studentId, normalizeExperience(request));
        return studentCvRepository.findExperience(studentId, experienceId)
                .orElseThrow(StudentCvNotFoundException::new);
    }

    @Transactional
    public StudentExperience updateExperience(long accountId, long experienceId, StudentExperienceRequest request) {
        long studentId = studentIdFor(accountId);
        if (studentCvRepository.updateExperience(studentId, experienceId, normalizeExperience(request)) != 1) {
            throw new StudentCvNotFoundException();
        }
        return studentCvRepository.findExperience(studentId, experienceId)
                .orElseThrow(StudentCvNotFoundException::new);
    }

    @Transactional
    public void deleteExperience(long accountId, long experienceId) {
        if (studentCvRepository.deleteExperience(studentIdFor(accountId), experienceId) != 1) {
            throw new StudentCvNotFoundException();
        }
    }

    @Transactional
    public StudentSkill createSkill(long accountId, StudentSkillRequest request) {
        long studentId = studentIdFor(accountId);
        try {
            long skillId = studentCvRepository.createSkill(studentId, normalizeSkill(request));
            return studentCvRepository.findSkill(studentId, skillId).orElseThrow(StudentCvNotFoundException::new);
        } catch (DuplicateKeyException exception) {
            throw new StudentCvConflictException("Vještina već postoji u CV-u.");
        }
    }

    @Transactional
    public StudentSkill updateSkill(long accountId, long skillId, StudentSkillRequest request) {
        long studentId = studentIdFor(accountId);
        try {
            if (studentCvRepository.updateSkill(studentId, skillId, normalizeSkill(request)) != 1) {
                throw new StudentCvNotFoundException();
            }
        } catch (DuplicateKeyException exception) {
            throw new StudentCvConflictException("Vještina već postoji u CV-u.");
        }
        return studentCvRepository.findSkill(studentId, skillId).orElseThrow(StudentCvNotFoundException::new);
    }

    @Transactional
    public void deleteSkill(long accountId, long skillId) {
        if (studentCvRepository.deleteSkill(studentIdFor(accountId), skillId) != 1) {
            throw new StudentCvNotFoundException();
        }
    }

    @Transactional
    public StudentInterest createInterest(long accountId, StudentInterestRequest request) {
        long studentId = studentIdFor(accountId);
        try {
            long interestId = studentCvRepository.createInterest(studentId, normalizeInterest(request));
            return studentCvRepository.findInterest(studentId, interestId).orElseThrow(StudentCvNotFoundException::new);
        } catch (DuplicateKeyException exception) {
            throw new StudentCvConflictException("Interesovanje već postoji u CV-u.");
        }
    }

    @Transactional
    public StudentInterest updateInterest(long accountId, long interestId, StudentInterestRequest request) {
        long studentId = studentIdFor(accountId);
        try {
            if (studentCvRepository.updateInterest(studentId, interestId, normalizeInterest(request)) != 1) {
                throw new StudentCvNotFoundException();
            }
        } catch (DuplicateKeyException exception) {
            throw new StudentCvConflictException("Interesovanje već postoji u CV-u.");
        }
        return studentCvRepository.findInterest(studentId, interestId)
                .orElseThrow(StudentCvNotFoundException::new);
    }

    @Transactional
    public void deleteInterest(long accountId, long interestId) {
        if (studentCvRepository.deleteInterest(studentIdFor(accountId), interestId) != 1) {
            throw new StudentCvNotFoundException();
        }
    }

    private long studentIdFor(long accountId) {
        return studentCvRepository.findStudentIdByAccountId(accountId).orElseThrow(StudentCvNotFoundException::new);
    }

    private StudentProfileInput normalizeProfile(StudentProfileRequest request) {
        requireRequest(request);
        String firstName = normalizeRequired(request.firstName(), 100);
        String lastName = normalizeRequired(request.lastName(), 100);
        String email = normalizeRequired(request.email(), 254);
        String phoneNumber = normalizeOptional(request.phoneNumber(), 50);
        String address = normalizeOptional(request.address(), 300);
        LocalDate dateOfBirth = request.dateOfBirth();

        if (!isValidEmail(email) || (dateOfBirth != null && (!DatabaseDate.isSupported(dateOfBirth)
                || dateOfBirth.isAfter(LocalDate.now(cvClock))))) {
            throw new InvalidStudentCvRequestException();
        }
        return new StudentProfileInput(firstName, lastName, email, phoneNumber, address, dateOfBirth);
    }

    private QualificationInput normalizeQualification(StudentQualificationRequest request) {
        requireRequest(request);
        String qualificationType = normalizeType(request.qualificationType(), QUALIFICATION_TYPES);
        String institutionName = normalizeRequired(request.institutionName(), 200);
        String title = normalizeRequired(request.title(), 200);
        String description = normalizeOptional(request.description(), textMaxLength);
        validateDateRange(request.startDate(), request.endDate());
        return new QualificationInput(
                qualificationType,
                institutionName,
                title,
                request.startDate(),
                request.endDate(),
                description
        );
    }

    private ExperienceInput normalizeExperience(StudentExperienceRequest request) {
        requireRequest(request);
        String experienceType = normalizeType(request.experienceType(), EXPERIENCE_TYPES);
        String organizationName = normalizeRequired(request.organizationName(), 200);
        String positionTitle = normalizeRequired(request.positionTitle(), 200);
        String description = normalizeOptional(request.description(), textMaxLength);
        validateDateRange(request.startDate(), request.endDate());
        return new ExperienceInput(
                experienceType,
                organizationName,
                positionTitle,
                request.startDate(),
                request.endDate(),
                description
        );
    }

    private SkillInput normalizeSkill(StudentSkillRequest request) {
        requireRequest(request);
        return new SkillInput(
                normalizeRequired(request.skillName(), 150),
                normalizeOptional(request.proficiencyLevel(), 50)
        );
    }

    private InterestInput normalizeInterest(StudentInterestRequest request) {
        requireRequest(request);
        return new InterestInput(normalizeRequired(request.interestName(), 150));
    }

    private void requireRequest(Object request) {
        if (request == null) {
            throw new InvalidStudentCvRequestException();
        }
    }

    private String normalizeType(String value, Set<String> allowedValues) {
        String normalized = normalizeRequired(value, 20);
        if (!allowedValues.contains(normalized)) {
            throw new InvalidStudentCvRequestException();
        }
        return normalized;
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || !DatabaseDate.isSupported(startDate)
                || (endDate != null && (!DatabaseDate.isSupported(endDate) || endDate.isBefore(startDate)))) {
            throw new InvalidStudentCvRequestException();
        }
    }

    private String normalizeRequired(String value, int maxLength) {
        String normalized = normalizeOptional(value, maxLength);
        if (normalized == null) {
            throw new InvalidStudentCvRequestException();
        }
        return normalized;
    }

    private String normalizeOptional(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.isEmpty()) {
            return null;
        }
        if (normalized.length() > maxLength) {
            throw new InvalidStudentCvRequestException();
        }
        return normalized;
    }

    private boolean isValidEmail(String email) {
        return EMAIL_PATTERN.matcher(email).matches();
    }
}
