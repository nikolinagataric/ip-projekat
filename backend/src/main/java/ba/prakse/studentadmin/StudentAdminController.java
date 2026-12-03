package ba.prakse.studentadmin;

import ba.prakse.common.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

// Ovdje fakultet upravlja studentskim nalozima i šalje CSV za uvoz.
@RestController
@Validated
@RequestMapping("/api/faculty/students")
public class StudentAdminController {
    private final StudentAdminService service;
    private final StudentCsvParser csvParser;

    StudentAdminController(StudentAdminService service, StudentCsvParser csvParser) {
        this.service = service;
        this.csvParser = csvParser;
    }

    @GetMapping
    PageResponse<StudentSummary> list(
            @RequestParam(required = false) @Size(max = 200) String q,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return service.list(q, active, page, size);
    }

    @GetMapping("/{studentId}")
    StudentDetails get(@PathVariable @Min(1) long studentId) {
        return service.get(studentId);
    }

    @PostMapping
    ResponseEntity<StudentDetails> create(@Valid @RequestBody CreateStudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{studentId}")
    StudentDetails update(@PathVariable @Min(1) long studentId,
            @Valid @RequestBody UpdateStudentRequest request) {
        return service.update(studentId, request);
    }

    @PatchMapping("/{studentId}/activation")
    StudentDetails activation(@PathVariable @Min(1) long studentId,
            @Valid @RequestBody ActivationRequest request) {
        return service.changeActivation(studentId, request.active());
    }

    @DeleteMapping("/{studentId}")
    ResponseEntity<Void> delete(@PathVariable @Min(1) long studentId) {
        service.delete(studentId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/import")
    CsvImportResult importCsv(@RequestPart("file") MultipartFile file) {
        List<CreateStudentRequest> students = csvParser.parse(file);
        return service.importStudents(students);
    }
}
