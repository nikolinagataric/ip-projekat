package ba.prakse.studentcv;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;

class StudentCvPdfRendererTest {

    @Test
    void rendersDiacriticsAndLongDescriptionAcrossPages() throws Exception {
        String longWord = "neprekinutuRiječZaProvjeruPrelamanja".repeat(12);
        String longDescription = ("Životopis čuva prelome redova i " + longWord + ".\n").repeat(180)
                + "ZAVRŠNI_MARKER_OPISA";
        StudentCvResponse cv = new StudentCvResponse(
                new StudentProfile("RA-1", "Čedomir", "Šćepanović", "čćžšđ@example.test", null, null, null),
                List.of(new StudentQualification(1, "EDUCATION", "Elektrotehnički fakultet", "Računarstvo", LocalDate.of(2020, 10, 1), null, longDescription)),
                List.of(), List.of(), List.of(), false
        );
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        new StudentCvPdfRenderer().render(cv, null, output);

        try (var document = Loader.loadPDF(output.toByteArray())) {
            String text = new PDFTextStripper().getText(document);
            assertThat(document.getNumberOfPages()).isGreaterThan(1);
            assertThat(text).contains("Čedomir Šćepanović", "čćžšđ@example.test", "ZAVRŠNI_MARKER_OPISA");
        }
    }

    @Test
    void rendersEmptyCvAndSkillWithoutProficiency() throws Exception {
        StudentCvResponse cv = new StudentCvResponse(
                new StudentProfile("VRLO-DUGAČAK-BROJ-INDEKSA-2026", "Ime ".repeat(20), "Prezime".repeat(20),
                        "dugačka.adresa.sa.čćžšđ@primjer.test", null, "Adresa\tbez\u0001kontrolnog znaka", null),
                List.of(), List.of(), List.of(new StudentSkill(1, "Kratko " + "neprekinutaRiječ".repeat(30), null)), List.of(), false
        );
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        new StudentCvPdfRenderer().render(cv, null, output);

        try (var document = Loader.loadPDF(output.toByteArray())) {
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("Nema unesenih kvalifikacija.", "Kratko", "neprekinutaRiječ");
        }
    }

    @Test
    void rendersLongSkillWithLevelAndMultilineContactOnce() throws Exception {
        String skill = "DUGA-OZNAKA-" + "neprekinutaRiječ".repeat(30);
        StudentCvResponse cv = new StudentCvResponse(
                new StudentProfile("RA-3", "Ana", "Anić", "prvi.red@example.test\ndrugi.red@example.test", null, null, null),
                List.of(), List.of(), List.of(new StudentSkill(1, skill, "Napredno")), List.of(), false
        );
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        new StudentCvPdfRenderer().render(cv, null, output);

        try (var document = Loader.loadPDF(output.toByteArray())) {
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("prvi.red@example.test", "drugi.red@example.test", "DUGA-OZNAKA", "Napredno");
            assertThat(text.split("DUGA-OZNAKA", -1)).hasSize(2);
        }
    }

    @Test
    void writesShortAndLongVisualArtifacts() throws Exception {
        Path directory = Path.of("target", "pdf-smoke");
        Files.createDirectories(directory);
        StudentCvPdfRenderer renderer = new StudentCvPdfRenderer();
        StudentCvResponse shortCv = new StudentCvResponse(
                new StudentProfile("RA-42", "Ćamil", "Žunić", "camil@example.test", "+387 65 123 456", "Banja Luka", null),
                List.of(), List.of(), List.of(new StudentSkill(1, "Java", "Napredno")), List.of(new StudentInterest(1, "Računarske mreže")), true
        );
        writeArtifacts(renderer, shortCv, photo(), directory.resolve("short"));

        StudentCvResponse labelCv = new StudentCvResponse(
                new StudentProfile("RA-43", "Mila", "Milić", "prvi.red@example.test\ndrugi.red@example.test", null, null, null),
                List.of(), List.of(), List.of(new StudentSkill(1, "DUGA-OZNAKA-" + "neprekinutaRiječ".repeat(30), "Napredno")), List.of(), false
        );
        writeArtifacts(renderer, labelCv, null, directory.resolve("long-label"));

        String text = ("Dugi opis sa čćžšđ i riječju " + "neprekinutaRiječ".repeat(20) + ".\n").repeat(120)
                + "ZAVRŠNI_MARKER_VIZUELNOG_PRIMJERA";
        StudentCvResponse longCv = new StudentCvResponse(
                new StudentProfile("RA-99", "Dugаčko ime ".repeat(10), "Prezime".repeat(15), "duga.adresa@example.test", null, null, null),
                List.of(new StudentQualification(1, "TRAINING", "Ustanova", "Program", LocalDate.of(2020, 1, 1), null, text)),
                List.of(), List.of(), List.of(), false
        );
        writeArtifacts(renderer, longCv, null, directory.resolve("long"));
    }

    private void writeArtifacts(StudentCvPdfRenderer renderer, StudentCvResponse cv, ByteArrayResource photo, Path base) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        renderer.render(cv, photo, output);
        Path pdf = base.resolveSibling(base.getFileName() + ".pdf");
        Files.write(pdf, output.toByteArray());
        try (var document = Loader.loadPDF(output.toByteArray())) {
            PDFRenderer pdfRenderer = new PDFRenderer(document);
            for (int page = 0; page < document.getNumberOfPages(); page++) {
                ImageIO.write(pdfRenderer.renderImageWithDPI(page, 144), "png", base.resolveSibling(base.getFileName() + "-page-" + (page + 1) + ".png").toFile());
            }
        }
    }

    private ByteArrayResource photo() throws Exception {
        BufferedImage image = new BufferedImage(120, 180, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        try {
            graphics.setColor(new Color(73, 119, 95));
            graphics.fillRect(0, 0, 120, 180);
            graphics.setColor(new Color(24, 57, 83));
            graphics.fillRect(20, 30, 80, 120);
        } finally {
            graphics.dispose();
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return new ByteArrayResource(output.toByteArray());
    }
}
