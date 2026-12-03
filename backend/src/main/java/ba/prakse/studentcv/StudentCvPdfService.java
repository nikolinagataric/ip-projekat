package ba.prakse.studentcv;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

// Ovdje učitavam sačuvani CV i fotografiju i pripremam PDF za preuzimanje.
@Service
public class StudentCvPdfService {

    private static final Logger logger = LoggerFactory.getLogger(StudentCvPdfService.class);

    private final StudentCvService studentCvService;
    private final StudentPhotoService studentPhotoService;
    private final StudentCvPdfRenderer studentCvPdfRenderer;

    public StudentCvPdfService(
            StudentCvService studentCvService,
            StudentPhotoService studentPhotoService,
            StudentCvPdfRenderer studentCvPdfRenderer
    ) {
        this.studentCvService = studentCvService;
        this.studentPhotoService = studentPhotoService;
        this.studentCvPdfRenderer = studentCvPdfRenderer;
    }

    public byte[] createPdf(long accountId) {
        StudentCvResponse cv = studentCvService.get(accountId);
        Resource photo = photoFor(accountId, cv.hasPhoto());
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            studentCvPdfRenderer.render(cv, photo, output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("CV PDF nije moguće pripremiti.", exception);
        }
    }

    private Resource photoFor(long accountId, boolean hasPhoto) {
        if (!hasPhoto) {
            return null;
        }
        try {
            return studentPhotoService.getPhoto(accountId);
        } catch (StudentPhotoException exception) {
            if (exception.status() == HttpStatus.NOT_FOUND) {
                logger.warn("Fotografija za PDF CV nije dostupna.");
                return null;
            }
            throw exception;
        }
    }
}
