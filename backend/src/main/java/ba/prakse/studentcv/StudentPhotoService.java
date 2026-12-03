package ba.prakse.studentcv;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.UUID;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

// Ovdje provjeravam sliku i čuvam je kao datoteku povezanu sa studentskim profilom.
@Service
public class StudentPhotoService {

    private static final Logger logger = LoggerFactory.getLogger(StudentPhotoService.class);
    private static final Pattern GENERATED_PHOTO_NAME = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.png"
    );

    private final StudentCvRepository studentCvRepository;
    private final Path photoDirectory;
    private final long maxBytes;
    private final long maxPixels;
    private final int maxDimension;

    public StudentPhotoService(
            StudentCvRepository studentCvRepository,
            @Value("${app.student-cv.photo-directory:student-cv-photos}") String photoDirectory,
            @Value("${app.student-cv.photo-max-bytes:5242880}") long maxBytes,
            @Value("${app.student-cv.photo-max-pixels:16000000}") long maxPixels,
            @Value("${app.student-cv.photo-max-dimension:1600}") int maxDimension
    ) {
        this.studentCvRepository = studentCvRepository;
        this.photoDirectory = Path.of(photoDirectory).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
        this.maxPixels = maxPixels;
        this.maxDimension = maxDimension;
    }

    public Resource getPhoto(long accountId) {
        StudentPhotoReference reference = studentCvRepository.findPhotoReferenceByAccountId(accountId)
                .orElseThrow(StudentCvNotFoundException::new);
        Path photo = resolveStoredPhoto(reference.photoPath());
        if (photo == null || !Files.isRegularFile(photo)) {
            throw new StudentPhotoException(HttpStatus.NOT_FOUND, "Fotografija nije pronađena.");
        }
        return new FileSystemResource(photo);
    }

    @Transactional
    public void savePhoto(long accountId, MultipartFile file) {
        validateFileSize(file);
        Path newPhoto = null;
        try {
            newPhoto = createPreparedPhoto(file);
            StudentPhotoReference current = studentCvRepository.lockPhotoReferenceByAccountId(accountId)
                    .orElseThrow(StudentCvNotFoundException::new);
            String relativePath = photoDirectory.relativize(newPhoto).toString().replace('\\', '/');
            if (studentCvRepository.updatePhotoPath(current.studentId(), relativePath) != 1) {
                throw new StudentCvNotFoundException();
            }
            afterCompletion(newPhoto, current.photoPath());
        } catch (RuntimeException exception) {
            deleteQuietly(newPhoto);
            throw exception;
        }
    }

    @Transactional
    public void deletePhoto(long accountId) {
        StudentPhotoReference current = studentCvRepository.lockPhotoReferenceByAccountId(accountId)
                .orElseThrow(StudentCvNotFoundException::new);
        if (current.photoPath() == null) {
            return;
        }
        if (studentCvRepository.updatePhotoPath(current.studentId(), null) != 1) {
            throw new StudentCvNotFoundException();
        }
        afterCompletion(null, current.photoPath());
    }

    public void deleteStoredPhotoAfterCommit(String photoReference) {
        if (photoReference != null) {
            afterCompletion(null, photoReference);
        }
    }

    private void validateFileSize(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new StudentPhotoException(HttpStatus.BAD_REQUEST, "Datoteka fotografije je prazna.");
        }
        if (file.getSize() > maxBytes) {
            throw new StudentPhotoException(HttpStatus.PAYLOAD_TOO_LARGE, "Fotografija može imati najviše 5 MiB.");
        }
    }

    private Path createPreparedPhoto(MultipartFile file) {
        try {
            Files.createDirectories(photoDirectory);
            if (Files.isSymbolicLink(photoDirectory)) {
                throw new IOException("Direktorij fotografija ne smije biti simbolička veza.");
            }
            ImageSize imageSize = inspectImage(file);
            BufferedImage original;
            try (InputStream input = file.getInputStream()) {
                original = ImageIO.read(input);
            }
            if (original == null) {
                throw unsupportedImage();
            }
            BufferedImage normalized = resize(original, imageSize.width(), imageSize.height());
            Path temporary = Files.createTempFile(photoDirectory, "upload-", ".png");
            try {
                if (!ImageIO.write(normalized, "png", temporary.toFile())) {
                    throw unsupportedImage();
                }
                Path destination = photoDirectory.resolve(UUID.randomUUID() + ".png");
                return Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                deleteQuietly(temporary);
            }
        } catch (StudentPhotoException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new StudentPhotoException(HttpStatus.BAD_REQUEST, "Fotografiju nije moguće obraditi.");
        }
    }

    private ImageSize inspectImage(MultipartFile file) throws IOException {
        try (InputStream input = file.getInputStream(); ImageInputStream imageInput = ImageIO.createImageInputStream(input)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
            if (!readers.hasNext()) {
                throw unsupportedImage();
            }
            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase();
                if (!format.equals("jpeg") && !format.equals("jpg") && !format.equals("png")) {
                    throw new StudentPhotoException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Dozvoljene su samo JPEG i PNG fotografije.");
                }
                reader.setInput(imageInput, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || (long) width * height > maxPixels) {
                    throw new StudentPhotoException(HttpStatus.BAD_REQUEST, "Fotografija ima nedozvoljene dimenzije.");
                }
                return new ImageSize(width, height);
            } finally {
                reader.dispose();
            }
        }
    }

    private BufferedImage resize(BufferedImage original, int width, int height) {
        int largest = Math.max(width, height);
        if (largest <= maxDimension) {
            return original;
        }
        double scale = (double) maxDimension / largest;
        int targetWidth = Math.max(1, (int) Math.round(width * scale));
        int targetHeight = Math.max(1, (int) Math.round(height * scale));
        BufferedImage resized = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = resized.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.drawImage(original, 0, 0, targetWidth, targetHeight, null);
        } finally {
            graphics.dispose();
        }
        return resized;
    }

    private void afterCompletion(Path newPhoto, String oldReference) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) {
                    deleteQuietly(resolveStoredPhoto(oldReference));
                } else {
                    deleteQuietly(newPhoto);
                }
            }
        });
    }

    private Path resolveStoredPhoto(String reference) {
        if (reference == null || reference.isBlank()) {
            return null;
        }
        Path relative;
        try {
            relative = Path.of(reference);
        } catch (RuntimeException exception) {
            logger.warn("Odbijena je nevažeća interna referenca fotografije studenta.");
            return null;
        }
        if (relative.isAbsolute()
                || relative.getNameCount() != 1
                || !GENERATED_PHOTO_NAME.matcher(relative.getFileName().toString()).matches()) {
            logger.warn("Odbijena je nevažeća interna referenca fotografije studenta.");
            return null;
        }
        Path resolved = photoDirectory.resolve(relative).normalize();
        if (!resolved.startsWith(photoDirectory)) {
            logger.warn("Odbijena je nevažeća interna referenca fotografije studenta.");
            return null;
        }
        Path current = photoDirectory;
        for (Path part : photoDirectory.relativize(resolved)) {
            current = current.resolve(part);
            if (Files.isSymbolicLink(current)) {
                logger.warn("Odbijena je simbolička veza u referenci fotografije studenta.");
                return null;
            }
        }
        return resolved;
    }

    private StudentPhotoException unsupportedImage() {
        return new StudentPhotoException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Dozvoljene su samo ispravne JPEG i PNG fotografije.");
    }

    private void deleteQuietly(Path path) {
        if (path == null) return;
        try {
            Files.deleteIfExists(path);
        } catch (IOException exception) {
            logger.warn("Čišćenje prethodne fotografije nije uspjelo.");
        }
    }

    private record ImageSize(int width, int height) {
    }
}
