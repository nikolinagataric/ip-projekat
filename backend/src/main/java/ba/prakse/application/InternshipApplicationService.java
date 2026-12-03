package ba.prakse.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import ba.prakse.common.PageResponse;
import ba.prakse.studentcv.StudentCvPdfService;
import ba.prakse.studentcv.StudentCvResponse;
import ba.prakse.studentcv.StudentCvService;
import ba.prakse.studentcv.StudentPhotoService;
import org.springframework.core.io.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Ovdje provjeravam prijavu i pravila odlučivanja. Prihvatanje i nastanak realizacije upisujem zajedno.
@Service
public class InternshipApplicationService {

    private final InternshipApplicationRepository applicationRepository;
    private final StudentCvService studentCvService;
    private final StudentPhotoService studentPhotoService;
    private final StudentCvPdfService studentCvPdfService;
    private final Clock internshipClock;

    public InternshipApplicationService(
            InternshipApplicationRepository applicationRepository,
            StudentCvService studentCvService,
            StudentPhotoService studentPhotoService,
            StudentCvPdfService studentCvPdfService,
            Clock internshipClock
    ) {
        this.applicationRepository = applicationRepository;
        this.studentCvService = studentCvService;
        this.studentPhotoService = studentPhotoService;
        this.studentCvPdfService = studentCvPdfService;
        this.internshipClock = internshipClock;
    }

    @Transactional
    public StudentApplicationSummary apply(long accountId, long internshipId) {
        long studentId = studentIdFor(accountId);
        if (applicationRepository.lockAvailableInternship(internshipId, LocalDate.now(internshipClock)).isEmpty()) {
            throw new ApplicationNotFoundException();
        }
        try {
            long applicationId = applicationRepository.create(internshipId, studentId, utcNow());
            return applicationRepository.findStudentDetail(accountId, applicationId)
                    .map(this::studentSummary)
                    .orElseThrow(ApplicationNotFoundException::new);
        } catch (DuplicateKeyException exception) {
            throw new ApplicationConflictException("Već ste prijavljeni na ovaj oglas.");
        }
    }

    public PageResponse<StudentApplicationSummary> listStudent(
            long accountId,
            ApplicationStatus status,
            String query,
            int page,
            int size
    ) {
        long total = applicationRepository.countStudent(accountId, status, query);
        List<StudentApplicationSummary> applications = applicationRepository.findStudentPage(
                        accountId, status, query, size, (long) page * size)
                .stream()
                .map(this::studentSummary)
                .toList();
        return new PageResponse<>(applications, page, size, total);
    }

    public StudentApplicationDetail getStudent(long accountId, long applicationId) {
        return applicationRepository.findStudentDetail(accountId, applicationId)
                .map(this::studentSummary)
                .map(StudentApplicationDetail::new)
                .orElseThrow(ApplicationNotFoundException::new);
    }

    public PageResponse<CompanyApplicationSummary> listCompany(
            long accountId,
            Long internshipId,
            ApplicationStatus status,
            int page,
            int size
    ) {
        long companyId = companyIdFor(accountId);
        long total = applicationRepository.countCompany(companyId, internshipId, status);
        List<CompanyApplicationSummary> applications = applicationRepository.findCompanyPage(
                        companyId, internshipId, status, size, (long) page * size)
                .stream()
                .map(this::companySummary)
                .toList();
        return new PageResponse<>(applications, page, size, total);
    }

    public CompanyApplicationDetail getCompany(long accountId, long applicationId) {
        ApplicationRow application = companyApplication(accountId, applicationId);
        StudentCvResponse cv = studentCvService.get(application.studentAccountId());
        return new CompanyApplicationDetail(companySummary(application), cv);
    }

    public Resource getCompanyPhoto(long accountId, long applicationId) {
        return studentPhotoService.getPhoto(companyApplication(accountId, applicationId).studentAccountId());
    }

    public byte[] getCompanyPdf(long accountId, long applicationId) {
        return studentCvPdfService.createPdf(companyApplication(accountId, applicationId).studentAccountId());
    }

    @Transactional
    public CompanyApplicationDetail decide(long accountId, long applicationId, ApplicationDecisionRequest request) {
        ApplicationStatus decision = decision(request);
        long companyId = companyIdFor(accountId);
        long internshipId = applicationRepository.findCompanyInternshipId(companyId, applicationId)
                .orElseThrow(ApplicationNotFoundException::new);

        if (!applicationRepository.lockCompanyInternship(companyId, internshipId)) {
            throw new ApplicationNotFoundException();
        }
        ApplicationRow application = applicationRepository.lockCompanyApplication(applicationId, internshipId)
                .orElseThrow(ApplicationNotFoundException::new);
        if (!"PENDING".equals(application.status())) {
            throw new ApplicationConflictException("Odluka o ovoj prijavi je već donesena.");
        }

        LocalDateTime now = utcNow();
        applicationRepository.decide(applicationId, decision, now);
        if (decision == ApplicationStatus.ACCEPTED) {
            applicationRepository.createPlacement(applicationId, now);
        }
        return getCompany(accountId, applicationId);
    }

    private long studentIdFor(long accountId) {
        return applicationRepository.findStudentId(accountId).orElseThrow(ApplicationNotFoundException::new);
    }

    private long companyIdFor(long accountId) {
        return applicationRepository.findCompanyIdByAccountId(accountId).orElseThrow(ApplicationNotFoundException::new);
    }

    private ApplicationRow companyApplication(long accountId, long applicationId) {
        return applicationRepository.findCompanyDetail(companyIdFor(accountId), applicationId)
                .orElseThrow(ApplicationNotFoundException::new);
    }

    private ApplicationStatus decision(ApplicationDecisionRequest request) {
        if (request == null || request.status() == null) {
            throw new InvalidApplicationRequestException();
        }
        try {
            ApplicationStatus status = ApplicationStatus.valueOf(request.status().trim());
            if (status == ApplicationStatus.PENDING) {
                throw new InvalidApplicationRequestException();
            }
            return status;
        } catch (IllegalArgumentException exception) {
            throw new InvalidApplicationRequestException();
        }
    }

    private StudentApplicationSummary studentSummary(ApplicationRow row) {
        return new StudentApplicationSummary(
                row.applicationId(), row.internshipId(), row.internshipTitle(), row.companyName(), row.status(),
                row.periodStartDate(), row.periodEndDate(), row.appliedAt(), row.decisionAt(), placement(row)
        );
    }

    private CompanyApplicationSummary companySummary(ApplicationRow row) {
        return new CompanyApplicationSummary(
                row.applicationId(), row.internshipId(), row.internshipTitle(), row.firstName(), row.lastName(),
                row.indexNumber(), row.status(), row.periodStartDate(), row.periodEndDate(), row.appliedAt(),
                row.decisionAt(), placement(row)
        );
    }

    private PlacementSummary placement(ApplicationRow row) {
        if (row.placementId() == null) {
            return null;
        }
        return new PlacementSummary(
                row.placementId(), row.periodStartDate(), row.periodEndDate(), row.placementCreatedAt());
    }

    private LocalDateTime utcNow() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }
}
