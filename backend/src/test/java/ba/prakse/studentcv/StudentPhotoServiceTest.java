package ba.prakse.studentcv;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.mock.web.MockMultipartFile;

class StudentPhotoServiceTest {

    private static final long ACCOUNT_ID = 12L;
    private static final long STUDENT_ID = 34L;

    @TempDir
    Path photoDirectory;

    @AfterEach
    void clearSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void savesNormalizedPhotoAndRemovesPreviousFileAfterCommit() throws Exception {
        StudentCvRepository repository = Mockito.mock(StudentCvRepository.class);
        String oldName = "00000000-0000-0000-0000-000000000001.png";
        Path oldPhoto = photoDirectory.resolve(oldName);
        Files.write(oldPhoto, png(20, 20));
        when(repository.lockPhotoReferenceByAccountId(ACCOUNT_ID))
                .thenReturn(Optional.of(new StudentPhotoReference(STUDENT_ID, oldName)));
        when(repository.updatePhotoPath(anyLong(), anyString())).thenReturn(1);
        StudentPhotoService service = service(repository);

        TransactionSynchronizationManager.initSynchronization();
        service.savePhoto(ACCOUNT_ID, imageFile("photo.jpeg", "image/jpeg", 2000, 1000));
        ArgumentCaptor<String> storedName = ArgumentCaptor.forClass(String.class);
        verify(repository).updatePhotoPath(eq(STUDENT_ID), storedName.capture());
        Path storedPhoto = photoDirectory.resolve(storedName.getValue());

        assertThat(storedName.getValue()).matches("[0-9a-f-]{36}\\.png");
        assertThat(ImageIO.read(storedPhoto.toFile()).getWidth()).isEqualTo(1600);
        assertThat(ImageIO.read(storedPhoto.toFile()).getHeight()).isEqualTo(800);

        TransactionSynchronizationManager.getSynchronizations()
                .forEach(synchronization -> synchronization.afterCompletion(TransactionSynchronization.STATUS_COMMITTED));

        assertThat(storedPhoto).exists();
        assertThat(oldPhoto).doesNotExist();
    }

    @Test
    void removesOnlyPreparedPhotoWhenDatabaseUpdateFails() throws Exception {
        StudentCvRepository repository = Mockito.mock(StudentCvRepository.class);
        String oldName = "00000000-0000-0000-0000-000000000002.png";
        Path oldPhoto = photoDirectory.resolve(oldName);
        Files.write(oldPhoto, png(20, 20));
        when(repository.lockPhotoReferenceByAccountId(ACCOUNT_ID))
                .thenReturn(Optional.of(new StudentPhotoReference(STUDENT_ID, oldName)));
        when(repository.updatePhotoPath(anyLong(), anyString())).thenReturn(0);

        assertThatThrownBy(() -> service(repository).savePhoto(ACCOUNT_ID, imageFile("photo.png", "image/png", 40, 30)))
                .isInstanceOf(StudentCvNotFoundException.class);

        assertThat(oldPhoto).exists();
        assertThat(Files.list(photoDirectory).toList()).containsExactly(oldPhoto);
    }

    @Test
    void removesPreparedPhotoWhenTransactionRollsBack() throws Exception {
        StudentCvRepository repository = Mockito.mock(StudentCvRepository.class);
        when(repository.lockPhotoReferenceByAccountId(ACCOUNT_ID))
                .thenReturn(Optional.of(new StudentPhotoReference(STUDENT_ID, null)));
        when(repository.updatePhotoPath(anyLong(), anyString())).thenReturn(1);

        TransactionSynchronizationManager.initSynchronization();
        service(repository).savePhoto(ACCOUNT_ID, imageFile("photo.png", "image/png", 40, 30));
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(synchronization -> synchronization.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

        assertThat(Files.list(photoDirectory).toList()).isEmpty();
    }

    @Test
    void rejectsInvalidContentDespiteAClaimedImageType() {
        MultipartFile fakeImage = new MockMultipartFile("file", "photo.png", "image/png", "not an image".getBytes());

        assertThatThrownBy(() -> service(Mockito.mock(StudentCvRepository.class)).savePhoto(ACCOUNT_ID, fakeImage))
                .isInstanceOfSatisfying(StudentPhotoException.class,
                        exception -> assertThat(exception.status()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE));
    }

    @Test
    void rejectsImageWhenMetadataExceedsPixelLimit() throws Exception {
        StudentPhotoService limitedService = new StudentPhotoService(
                Mockito.mock(StudentCvRepository.class),
                photoDirectory.toString(),
                5 * 1024 * 1024,
                10,
                1600
        );

        assertThatThrownBy(() -> limitedService.savePhoto(ACCOUNT_ID, imageFile("photo.png", "image/png", 4, 3)))
                .isInstanceOfSatisfying(StudentPhotoException.class,
                        exception -> assertThat(exception.status()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void doesNotReadTraversalOrNonGeneratedReferences() {
        StudentCvRepository repository = Mockito.mock(StudentCvRepository.class);
        when(repository.findPhotoReferenceByAccountId(ACCOUNT_ID))
                .thenReturn(Optional.of(new StudentPhotoReference(STUDENT_ID, "../outside.png")));

        assertThatThrownBy(() -> service(repository).getPhoto(ACCOUNT_ID))
                .isInstanceOfSatisfying(StudentPhotoException.class,
                        exception -> assertThat(exception.status()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void removesPreparedPhotoWhenLockFailsOrStudentIsMissing() throws Exception {
        StudentCvRepository failingRepository = Mockito.mock(StudentCvRepository.class);
        when(failingRepository.lockPhotoReferenceByAccountId(ACCOUNT_ID)).thenThrow(new IllegalStateException("lock"));
        assertThatThrownBy(() -> service(failingRepository).savePhoto(ACCOUNT_ID, imageFile("photo.png", "image/png", 40, 30)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(Files.list(photoDirectory).toList()).isEmpty();

        StudentCvRepository missingRepository = Mockito.mock(StudentCvRepository.class);
        when(missingRepository.lockPhotoReferenceByAccountId(ACCOUNT_ID)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service(missingRepository).savePhoto(ACCOUNT_ID, imageFile("photo.png", "image/png", 40, 30)))
                .isInstanceOf(StudentCvNotFoundException.class);
        assertThat(Files.list(photoDirectory).toList()).isEmpty();
    }

    private StudentPhotoService service(StudentCvRepository repository) {
        return new StudentPhotoService(repository, photoDirectory.toString(), 5 * 1024 * 1024, 16_000_000, 1600);
    }

    private MultipartFile imageFile(String name, String contentType, int width, int height) throws IOException {
        return new MockMultipartFile("file", name, contentType, png(width, height));
    }

    private byte[] png(int width, int height) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return output.toByteArray();
        }
    }
}
