package ba.prakse.studentcv;

import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

// Ovdje pomoću PDFBoxa raspoređujem podatke i fotografiju na stranice PDF dokumenta.
@Component
public class StudentCvPdfRenderer {

    private static final float LEFT = 54;
    private static final float RIGHT = 54;
    private static final float TOP = 54;
    private static final float BOTTOM = 48;
    private static final float WIDTH = PDRectangle.A4.getWidth() - LEFT - RIGHT;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final Color NAVY = new Color(24, 57, 83);
    private static final Color GREEN = new Color(73, 119, 95);
    private static final Color TEXT = new Color(35, 44, 51);

    public void render(StudentCvResponse cv, Resource photoResource, OutputStream output) throws IOException {
        try (PDDocument document = new PDDocument(); InputStream fontStream = fontStream()) {
            PDFont font = PDType0Font.load(document, fontStream, true);
            Layout layout = new Layout(document, font);
            layout.title("Curriculum Vitae");
            layout.profile(cv.profile(), photoResource);
            layout.section("Obrazovanje i usavršavanje");
            if (cv.qualifications().isEmpty()) layout.muted("Nema unesenih kvalifikacija.");
            for (StudentQualification item : cv.qualifications()) {
                layout.entry(item.qualificationType().equals("EDUCATION") ? "Obrazovanje" : "Usavršavanje",
                        item.institutionName(), item.title(), item.startDate(), item.endDate(), item.description());
            }
            layout.section("Radno iskustvo i prethodne prakse");
            if (cv.experiences().isEmpty()) layout.muted("Nema unesenog iskustva.");
            for (StudentExperience item : cv.experiences()) {
                layout.entry(item.experienceType().equals("WORK") ? "Radno iskustvo" : "Prethodna praksa",
                        item.organizationName(), item.positionTitle(), item.startDate(), item.endDate(), item.description());
            }
            layout.section("Vještine");
            if (cv.skills().isEmpty()) layout.muted("Nema unesenih vještina.");
            for (StudentSkill item : cv.skills()) {
                if (item.proficiencyLevel() == null || item.proficiencyLevel().isBlank()) {
                    layout.paragraphs(item.skillName(), 10, TEXT, WIDTH);
                } else {
                    layout.labelValue(item.skillName(), item.proficiencyLevel());
                }
            }
            layout.section("Interesovanja");
            if (cv.interests().isEmpty()) layout.muted("Nema unesenih interesovanja.");
            for (StudentInterest item : cv.interests()) layout.bullet(item.interestName());
            layout.close();
            document.save(output);
        }
    }

    private InputStream fontStream() {
        InputStream stream = getClass().getResourceAsStream("/fonts/NotoSans.ttf");
        if (stream == null) throw new IllegalStateException("Nedostaje font za PDF CV.");
        return stream;
    }

    private static final class Layout {
        private final PDDocument document;
        private final PDFont font;
        private PDPage page;
        private PDPageContentStream content;
        private float y;

        private Layout(PDDocument document, PDFont font) throws IOException {
            this.document = document;
            this.font = font;
            newPage();
        }

        private void title(String text) throws IOException {
            text(text, LEFT, y, 20, NAVY);
            y -= 34;
        }

        private void profile(StudentProfile profile, Resource photoResource) throws IOException {
            float photoWidth = 92;
            float textWidth = photoResource == null ? WIDTH : WIDTH - photoWidth - 18;
            float startY = y;
            paragraphs(profile.firstName() + " " + profile.lastName(), 15, NAVY, textWidth);
            y -= 24;
            labelValue("Broj indeksa", profile.indexNumber(), textWidth);
            labelValue("Email", profile.email(), textWidth);
            labelValue("Telefon", valueOr(profile.phoneNumber(), "Nije navedeno."), textWidth);
            labelValue("Adresa", valueOr(profile.address(), "Nije navedena."), textWidth);
            labelValue("Datum rođenja", profile.dateOfBirth() == null ? "Nije naveden." : DATE.format(profile.dateOfBirth()), textWidth);
            if (photoResource != null) drawPhoto(photoResource, LEFT + textWidth + 18, startY, photoWidth);
            y -= 8;
        }

        private void drawPhoto(Resource resource, float x, float top, float maxSize) throws IOException {
            try (InputStream input = resource.getInputStream()) {
                byte[] imageBytes = input.readAllBytes();
                BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageBytes));
                if (image == null) return;
                PDImageXObject pdfImage = PDImageXObject.createFromByteArray(document, imageBytes, "student-photo");
                float scale = Math.min(maxSize / image.getWidth(), maxSize / image.getHeight());
                float width = image.getWidth() * scale;
                float height = image.getHeight() * scale;
                content.drawImage(pdfImage, x + (maxSize - width) / 2, top - height, width, height);
            }
        }

        private void section(String name) throws IOException {
            if (y < BOTTOM + 80) newPage();
            line(LEFT, y + 8, LEFT + WIDTH, y + 8, GREEN);
            y -= 12;
            text(name, LEFT, y, 13, NAVY);
            y -= 20;
        }

        private void entry(String type, String primary, String secondary, LocalDate start, LocalDate end, String description) throws IOException {
            ensure(46);
            text(type + " | " + dateRange(start, end), LEFT, y, 9, GREEN);
            y -= 14;
            paragraphs(primary, 11, NAVY, WIDTH);
            paragraphs(secondary, 10, TEXT, WIDTH);
            if (description != null) paragraphs(description, 9, TEXT, WIDTH);
            y -= 6;
        }

        private void labelValue(String label, String value) throws IOException { labelValue(label, value, WIDTH); }

        private void labelValue(String label, String value, float maxWidth) throws IOException {
            label = normalize(label == null ? "" : label);
            value = normalize(value == null ? "" : value);
            if (value.isEmpty()) {
                return;
            }
            if (label.contains("\n") || label.contains("\r") || value.contains("\n") || value.contains("\r")) {
                paragraphs(label, 9, NAVY, maxWidth);
                paragraphs(value, 9, TEXT, maxWidth);
                return;
            }
            ensure(24);
            float labelWidth = width(label + ":", 9) + 8;
            if (labelWidth > maxWidth * 0.42f) {
                paragraphs(label, 9, NAVY, maxWidth);
                paragraphs(value, 9, TEXT, maxWidth);
                return;
            }
            text(label + ":", LEFT, y, 9, NAVY);
            List<String> lines = wrap(value, maxWidth - labelWidth, 9);
            text(lines.get(0), LEFT + labelWidth, y, 9, TEXT);
            y -= 13;
            for (int index = 1; index < lines.size(); index++) {
                ensure(13);
                text(lines.get(index), LEFT + labelWidth, y, 9, TEXT);
                y -= 13;
            }
        }

        private void bullet(String value) throws IOException {
            ensure(18);
            text("•", LEFT, y, 10, GREEN);
            List<String> lines = wrap(value, WIDTH - 14, 10);
            for (String line : lines) { text(line, LEFT + 14, y, 10, TEXT); y -= 13; ensure(13); }
        }

        private void muted(String value) throws IOException { paragraphs(value, 9, TEXT, WIDTH); y -= 6; }

        private void paragraphs(String value, float size, Color color, float width) throws IOException {
            for (String paragraph : normalize(valueOr(value, "")).split("\\R", -1)) {
                for (String line : wrap(paragraph, width, size)) { ensure(size + 5); text(line, LEFT, y, size, color); y -= size + 5; }
            }
        }

        private List<String> wrap(String value, float maxWidth, float size) throws IOException {
            List<String> lines = new ArrayList<>();
            StringBuilder line = new StringBuilder();
            for (String token : normalize(value).split("(?<=\\s)|(?=\\s)")) {
                if (width(line + token, size) <= maxWidth) {
                    line.append(token);
                    continue;
                }
                if (!line.isEmpty()) {
                    lines.add(line.toString().trim());
                    line.setLength(0);
                    token = token.trim();
                }
                for (int index = 0; index < token.length(); index++) {
                    String character = String.valueOf(token.charAt(index));
                    if (!line.isEmpty() && width(line + character, size) > maxWidth) {
                        lines.add(line.toString());
                        line.setLength(0);
                    }
                    line.append(character);
                }
            }
            if (!line.isEmpty()) lines.add(line.toString().trim());
            return lines.isEmpty() ? List.of("") : lines;
        }

        private void ensure(float height) throws IOException { if (y - height < BOTTOM) newPage(); }

        private void newPage() throws IOException {
            if (content != null) content.close();
            page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            content = new PDPageContentStream(document, page);
            y = page.getMediaBox().getHeight() - TOP;
        }

        private void close() throws IOException { content.close(); }

        private void text(String value, float x, float baseline, float size, Color color) throws IOException {
            content.beginText(); content.setFont(font, size); content.setNonStrokingColor(color); content.newLineAtOffset(x, baseline); content.showText(value); content.endText();
        }

        private float width(String value, float size) throws IOException { return font.getStringWidth(value) / 1000 * size; }

        private void line(float x1, float y1, float x2, float y2, Color color) throws IOException {
            content.setStrokingColor(color); content.moveTo(x1, y1); content.lineTo(x2, y2); content.stroke();
        }

        private String dateRange(LocalDate start, LocalDate end) { return DATE.format(start) + " – " + (end == null ? "U toku" : DATE.format(end)); }
        private String valueOr(String value, String fallback) { return value == null || value.isBlank() ? fallback : value; }
        private String normalize(String value) {
            StringBuilder normalized = new StringBuilder();
            for (int index = 0; index < value.length(); index++) {
                char character = value.charAt(index);
                if (character == '\t') normalized.append("    ");
                else if (Character.isISOControl(character) && character != '\n' && character != '\r') normalized.append(' ');
                else normalized.append(character);
            }
            return normalized.toString();
        }
    }
}
