package ba.prakse.studentcv;

import ba.prakse.auth.AccountPrincipal;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;

// Ovdje student čita i uređuje svoj CV i fotografiju te preuzima CV kao PDF.
@RestController
@Validated
@RequestMapping("/api/student/cv")
public class StudentCvController {

    private final StudentCvService studentCvService;
    private final StudentPhotoService studentPhotoService;
    private final StudentCvPdfService studentCvPdfService;

    public StudentCvController(
            StudentCvService studentCvService,
            StudentPhotoService studentPhotoService,
            StudentCvPdfService studentCvPdfService
    ) {
        this.studentCvService = studentCvService;
        this.studentPhotoService = studentPhotoService;
        this.studentCvPdfService = studentCvPdfService;
    }

    @GetMapping
    public StudentCvResponse get(@AuthenticationPrincipal AccountPrincipal principal) {
        return studentCvService.get(principal.accountId());
    }

    @GetMapping(value = "/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> getPdf(@AuthenticationPrincipal AccountPrincipal principal) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_PDF)
                .header("Content-Disposition", ContentDisposition.attachment().filename("cv.pdf").build().toString())
                .body(studentCvPdfService.createPdf(principal.accountId()));
    }

    @GetMapping(value = "/photo", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<Resource> getPhoto(@AuthenticationPrincipal AccountPrincipal principal) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_PNG)
                .body(studentPhotoService.getPhoto(principal.accountId()));
    }

    @PutMapping(value = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> savePhoto(
            @AuthenticationPrincipal AccountPrincipal principal,
            @RequestPart("file") MultipartFile file
    ) {
        studentPhotoService.savePhoto(principal.accountId(), file);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/photo")
    public ResponseEntity<Void> deletePhoto(@AuthenticationPrincipal AccountPrincipal principal) {
        studentPhotoService.deletePhoto(principal.accountId());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/profile")
    public StudentProfile updateProfile(
            @AuthenticationPrincipal AccountPrincipal principal,
            @RequestBody StudentProfileRequest request
    ) {
        return studentCvService.updateProfile(principal.accountId(), request);
    }

    @PostMapping("/qualifications")
    public ResponseEntity<StudentQualification> createQualification(
            @AuthenticationPrincipal AccountPrincipal principal,
            @RequestBody StudentQualificationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(studentCvService.createQualification(principal.accountId(), request));
    }

    @PutMapping("/qualifications/{qualificationId}")
    public StudentQualification updateQualification(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Min(1) long qualificationId,
            @RequestBody StudentQualificationRequest request
    ) {
        return studentCvService.updateQualification(principal.accountId(), qualificationId, request);
    }

    @DeleteMapping("/qualifications/{qualificationId}")
    public ResponseEntity<Void> deleteQualification(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Min(1) long qualificationId
    ) {
        studentCvService.deleteQualification(principal.accountId(), qualificationId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/experiences")
    public ResponseEntity<StudentExperience> createExperience(
            @AuthenticationPrincipal AccountPrincipal principal,
            @RequestBody StudentExperienceRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(studentCvService.createExperience(principal.accountId(), request));
    }

    @PutMapping("/experiences/{experienceId}")
    public StudentExperience updateExperience(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Min(1) long experienceId,
            @RequestBody StudentExperienceRequest request
    ) {
        return studentCvService.updateExperience(principal.accountId(), experienceId, request);
    }

    @DeleteMapping("/experiences/{experienceId}")
    public ResponseEntity<Void> deleteExperience(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Min(1) long experienceId
    ) {
        studentCvService.deleteExperience(principal.accountId(), experienceId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/skills")
    public ResponseEntity<StudentSkill> createSkill(
            @AuthenticationPrincipal AccountPrincipal principal,
            @RequestBody StudentSkillRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentCvService.createSkill(principal.accountId(), request));
    }

    @PutMapping("/skills/{skillId}")
    public StudentSkill updateSkill(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Min(1) long skillId,
            @RequestBody StudentSkillRequest request
    ) {
        return studentCvService.updateSkill(principal.accountId(), skillId, request);
    }

    @DeleteMapping("/skills/{skillId}")
    public ResponseEntity<Void> deleteSkill(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Min(1) long skillId
    ) {
        studentCvService.deleteSkill(principal.accountId(), skillId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/interests")
    public ResponseEntity<StudentInterest> createInterest(
            @AuthenticationPrincipal AccountPrincipal principal,
            @RequestBody StudentInterestRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(studentCvService.createInterest(principal.accountId(), request));
    }

    @PutMapping("/interests/{interestId}")
    public StudentInterest updateInterest(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Min(1) long interestId,
            @RequestBody StudentInterestRequest request
    ) {
        return studentCvService.updateInterest(principal.accountId(), interestId, request);
    }

    @DeleteMapping("/interests/{interestId}")
    public ResponseEntity<Void> deleteInterest(
            @AuthenticationPrincipal AccountPrincipal principal,
            @PathVariable @Min(1) long interestId
    ) {
        studentCvService.deleteInterest(principal.accountId(), interestId);
        return ResponseEntity.noContent().build();
    }
}
