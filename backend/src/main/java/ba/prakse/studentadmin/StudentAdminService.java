package ba.prakse.studentadmin;

import ba.prakse.common.DatabaseDate;
import ba.prakse.common.PageResponse;
import ba.prakse.studentcv.StudentPhotoService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Ovdje provjeravam podatke studenata i organizujem uvoz CSV-a kao jednu transakciju.
@Service
public class StudentAdminService {
    private final StudentRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final Validator validator;
    private final StudentPhotoService photoService;

    StudentAdminService(StudentRepository repository, PasswordEncoder passwordEncoder, Validator validator,
            StudentPhotoService photoService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.validator = validator;
        this.photoService = photoService;
    }

    public PageResponse<StudentSummary> list(String query, Boolean active, int page, int size) {
        String normalized = optional(query);
        return new PageResponse<>(repository.findPage(normalized, active, size, (long) page * size),
                page, size, repository.count(normalized, active));
    }

    public StudentDetails get(long studentId) {
        return repository.findById(studentId).orElseThrow(this::notFound);
    }

    @Transactional
    public StudentDetails create(CreateStudentRequest request) {
        StudentDraft student = prepare(request, null);
        ensureAvailable(student, null, null);
        try {
            return insert(student);
        } catch (DataIntegrityViolationException exception) {
            throw conflict("Podaci studenta su u međuvremenu zauzeti.");
        }
    }

    @Transactional
    public StudentDetails update(long studentId, UpdateStudentRequest request) {
        StudentDetails current = repository.lockById(studentId).orElseThrow(this::notFound);
        StudentDraft student = prepare(request, current);
        ensureAvailable(student, studentId, null);
        try {
            if (repository.update(studentId, student) != 1) throw notFound();
        } catch (DataIntegrityViolationException exception) {
            throw conflict("Indeks ili email su u međuvremenu zauzeti.");
        }
        return repository.findById(studentId).orElseThrow(this::notFound);
    }

    @Transactional
    public StudentDetails changeActivation(long studentId, boolean active) {
        repository.lockById(studentId).orElseThrow(this::notFound);
        if (repository.updateActivation(studentId, active) != 1) throw notFound();
        return repository.findById(studentId).orElseThrow(this::notFound);
    }

    @Transactional
    public void delete(long studentId) {
        StudentDetails student = repository.lockById(studentId).orElseThrow(this::notFound);
        if (repository.hasApplications(studentId)) {
            throw conflict("Student ima prijave i ne može biti obrisan. Možete ga zasebno deaktivirati.");
        }
        String photoPath = repository.photoPath(studentId);
        repository.delete(studentId, student.accountId());
        photoService.deleteStoredPhotoAfterCommit(photoPath);
    }

    @Transactional
    public CsvImportResult importStudents(List<CreateStudentRequest> requests) {
        List<StudentDraft> students = new java.util.ArrayList<>();
        Map<String, Integer> usernames = new HashMap<>();
        Map<String, Integer> indexes = new HashMap<>();
        Map<String, Integer> emails = new HashMap<>();
        for (int index = 0; index < requests.size(); index++) {
            int csvRow = index + 2;
            StudentDraft student = prepare(requests.get(index), csvRow);
            duplicateInFile(usernames, student.username(), csvRow, "username");
            duplicateInFile(indexes, student.indexNumber(), csvRow, "indexNumber");
            duplicateInFile(emails, student.email(), csvRow, "email");
            students.add(student);
        }
        for (int index = 0; index < students.size(); index++) {
            ensureAvailable(students.get(index), null, index + 2);
        }
        try {
            for (StudentDraft student : students) insert(student);
        } catch (DataIntegrityViolationException exception) {
            throw conflict("Uvoz je poništen jer su podaci u međuvremenu zauzeti.");
        }
        return new CsvImportResult(students.size());
    }

    private StudentDetails insert(StudentDraft student) {
        long accountId = repository.createAccount(student, passwordEncoder.encode(student.password()),
                LocalDateTime.now(ZoneOffset.UTC));
        long studentId = repository.createStudent(accountId, student);
        return repository.findById(studentId).orElseThrow(this::notFound);
    }

    private StudentDraft prepare(CreateStudentRequest request, Integer csvRow) {
        validate(request, csvRow);
        validateBirthDate(request.dateOfBirth(), csvRow);
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw invalid(csvRow, "password", "lozinka može imati najviše 72 UTF-8 bajta");
        }
        return new StudentDraft(required(request.username()), request.password(), required(request.indexNumber()),
                required(request.firstName()), required(request.lastName()), required(request.email()),
                optional(request.phoneNumber()), optional(request.address()), request.dateOfBirth(),
                request.active() == null || request.active());
    }

    private StudentDraft prepare(UpdateStudentRequest request, StudentDetails current) {
        validate(request, null);
        validateBirthDate(request.dateOfBirth(), null);
        return new StudentDraft(current.username(), null, required(request.indexNumber()), required(request.firstName()),
                required(request.lastName()), required(request.email()), optional(request.phoneNumber()),
                optional(request.address()), request.dateOfBirth(), current.active());
    }

    private void validate(Object request, Integer csvRow) {
        Set<ConstraintViolation<Object>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            ConstraintViolation<Object> violation = violations.iterator().next();
            throw invalid(csvRow, violation.getPropertyPath().toString(), "neispravna vrijednost");
        }
    }

    private void validateBirthDate(LocalDate birthDate, Integer csvRow) {
        if (birthDate != null && !DatabaseDate.isSupported(birthDate)) {
            throw invalid(csvRow, "dateOfBirth", "datum mora biti od 1000. do 9999. godine");
        }
    }

    private void ensureAvailable(StudentDraft student, Long excludedStudentId, Integer csvRow) {
        String field = repository.conflict(student.username(), student.indexNumber(), student.email(), excludedStudentId);
        if (field != null) throw invalidConflict(csvRow, field);
    }

    private void duplicateInFile(Map<String, Integer> seen, String value, int row, String field) {
        Integer first = seen.putIfAbsent(value.toLowerCase(Locale.ROOT), row);
        if (first != null) {
            throw StudentCsvParser.row(row, field, "duplikat vrijednosti iz reda " + first);
        }
    }

    private StudentAdminException invalid(Integer row, String field, String reason) {
        return row == null
                ? new StudentAdminException(HttpStatus.BAD_REQUEST, "Polje " + field + ": " + reason + ".")
                : StudentCsvParser.row(row, field, reason);
    }

    private StudentAdminException invalidConflict(Integer row, String field) {
        String reason = switch (field) {
            case "username" -> "korisničko ime je već zauzeto";
            case "indexNumber" -> "broj indeksa je već zauzet";
            default -> "email je već zauzet";
        };
        return row == null ? conflict(reason + ".") : StudentCsvParser.row(row, field, reason);
    }

    private StudentAdminException notFound() {
        return new StudentAdminException(HttpStatus.NOT_FOUND, "Student nije pronađen.");
    }

    private StudentAdminException conflict(String message) {
        return new StudentAdminException(HttpStatus.CONFLICT, message);
    }

    private String required(String value) {
        return value.trim();
    }

    private String optional(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        return value.trim();
    }
}
