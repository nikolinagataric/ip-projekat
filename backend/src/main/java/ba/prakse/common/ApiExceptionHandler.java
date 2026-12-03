package ba.prakse.common;

import ba.prakse.company.CompanyNotFoundException;
import ba.prakse.company.InvalidCompanyRequestException;
import ba.prakse.company.UsernameAlreadyTakenException;
import ba.prakse.application.ApplicationConflictException;
import ba.prakse.application.ApplicationNotFoundException;
import ba.prakse.application.InvalidApplicationRequestException;
import ba.prakse.internship.InternshipConflictException;
import ba.prakse.internship.InternshipNotFoundException;
import ba.prakse.internship.InvalidInternshipRequestException;
import ba.prakse.studentcv.InvalidStudentCvRequestException;
import ba.prakse.studentcv.StudentCvConflictException;
import ba.prakse.studentcv.StudentCvNotFoundException;
import ba.prakse.studentcv.StudentPhotoException;
import ba.prakse.weeklylog.WeeklyLogException;
import ba.prakse.evaluation.EvaluationException;
import ba.prakse.recommendation.RecommendationException;
import ba.prakse.studentadmin.StudentAdminException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

// Ovdje greške iz backenda pretvaram u HTTP statuse i poruke za klijenta.
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({MethodArgumentNotValidException.class, ConstraintViolationException.class})
    public ResponseEntity<ApiError> handleValidationException(Exception exception) {
        return ResponseEntity.badRequest().body(new ApiError("Neispravni podaci zahtjeva."));
    }

    @ExceptionHandler(CompanyNotFoundException.class)
    public ResponseEntity<ApiError> handleCompanyNotFound(CompanyNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError("Kompanija nije pronađena."));
    }

    @ExceptionHandler(InvalidCompanyRequestException.class)
    public ResponseEntity<ApiError> handleInvalidCompanyRequest(InvalidCompanyRequestException exception) {
        return ResponseEntity.badRequest().body(new ApiError("Neispravni podaci zahtjeva."));
    }

    @ExceptionHandler(UsernameAlreadyTakenException.class)
    public ResponseEntity<ApiError> handleUsernameAlreadyTaken(UsernameAlreadyTakenException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError("Korisničko ime je već zauzeto."));
    }

    @ExceptionHandler(InternshipNotFoundException.class)
    public ResponseEntity<ApiError> handleInternshipNotFound(InternshipNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError("Oglas nije pronađen."));
    }

    @ExceptionHandler(InvalidInternshipRequestException.class)
    public ResponseEntity<ApiError> handleInvalidInternshipRequest(InvalidInternshipRequestException exception) {
        return ResponseEntity.badRequest().body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(InternshipConflictException.class)
    public ResponseEntity<ApiError> handleInternshipConflict(InternshipConflictException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(ApplicationNotFoundException.class)
    public ResponseEntity<ApiError> handleApplicationNotFound(ApplicationNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError("Prijava ili dostupan oglas nije pronađen."));
    }

    @ExceptionHandler(InvalidApplicationRequestException.class)
    public ResponseEntity<ApiError> handleInvalidApplicationRequest(InvalidApplicationRequestException exception) {
        return ResponseEntity.badRequest().body(new ApiError("Neispravni podaci prijave."));
    }

    @ExceptionHandler(ApplicationConflictException.class)
    public ResponseEntity<ApiError> handleApplicationConflict(ApplicationConflictException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(StudentCvNotFoundException.class)
    public ResponseEntity<ApiError> handleStudentCvNotFound(StudentCvNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError("CV stavka nije pronađena."));
    }

    @ExceptionHandler(InvalidStudentCvRequestException.class)
    public ResponseEntity<ApiError> handleInvalidStudentCvRequest(InvalidStudentCvRequestException exception) {
        return ResponseEntity.badRequest().body(new ApiError("Neispravni podaci CV-a."));
    }

    @ExceptionHandler(StudentCvConflictException.class)
    public ResponseEntity<ApiError> handleStudentCvConflict(StudentCvConflictException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(StudentPhotoException.class)
    public ResponseEntity<ApiError> handleStudentPhoto(StudentPhotoException exception) {
        return ResponseEntity.status(exception.status()).body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> handleMaxUploadSize(HttpServletRequest request) {
        String message = csvUpload(request) ? "CSV datoteka može imati najviše 1 MiB."
                : "Fotografija može imati najviše 5 MiB.";
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(new ApiError(message));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiError> handleMissingMultipartPart(HttpServletRequest request) {
        String message = csvUpload(request) ? "CSV datoteka je obavezna." : "Datoteka fotografije je obavezna.";
        return ResponseEntity.badRequest().body(new ApiError(message));
    }

    private boolean csvUpload(HttpServletRequest request) {
        return request.getRequestURI().equals(request.getContextPath() + "/api/faculty/students/import");
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> handleUnreadableRequest(Exception exception) {
        return ResponseEntity.badRequest().body(new ApiError("Neispravni podaci zahtjeva."));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ApiError> handleDuplicateKey(DuplicateKeyException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError("Konflikt podataka."));
    }

    @ExceptionHandler(WeeklyLogException.class)
    public ResponseEntity<ApiError> handleWeeklyLog(WeeklyLogException exception) {
        return ResponseEntity.status(exception.status()).body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(EvaluationException.class)
    public ResponseEntity<ApiError> handleEvaluation(EvaluationException exception) {
        return ResponseEntity.status(exception.status()).body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(StudentAdminException.class)
    public ResponseEntity<ApiError> handleStudentAdmin(StudentAdminException exception) {
        return ResponseEntity.status(exception.status()).body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(RecommendationException.class)
    public ResponseEntity<ApiError> handleRecommendation(RecommendationException exception) {
        return ResponseEntity.status(exception.status()).body(new ApiError(exception.getMessage()));
    }
}
