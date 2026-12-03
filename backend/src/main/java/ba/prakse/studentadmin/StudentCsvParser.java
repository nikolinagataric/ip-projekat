package ba.prakse.studentadmin;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

// Ovdje čitam zaglavlje i redove CSV-a i pretvaram ih u zahtjeve za unos studenata.
@Component
class StudentCsvParser {
    private static final List<String> HEADER = List.of(
            "username", "password", "indexNumber", "firstName", "lastName", "email");
    private final long maxBytes;
    private final int maxRows;

    StudentCsvParser(
            @Value("${app.student-import.max-bytes:1048576}") long maxBytes,
            @Value("${app.student-import.max-rows:1000}") int maxRows
    ) {
        this.maxBytes = maxBytes;
        this.maxRows = maxRows;
    }

    List<CreateStudentRequest> parse(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw invalid("CSV datoteka je prazna.");
        }
        if (file.getSize() > maxBytes) {
            throw new StudentAdminException(HttpStatus.PAYLOAD_TOO_LARGE, "CSV datoteka može imati najviše 1 MiB.");
        }
        String text;
        try {
            byte[] bytes = file.getBytes();
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException exception) {
            throw invalid("CSV datoteka mora biti ispravan UTF-8 tekst.");
        } catch (Exception exception) {
            throw invalid("CSV datoteku nije moguće pročitati.");
        }
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }
        List<CsvRecord> records = records(text);
        if (records.isEmpty() || !records.get(0).values().equals(HEADER)) {
            throw invalid("Zaglavlje mora biti: " + String.join(",", HEADER));
        }
        if (records.size() == 1) {
            throw invalid("CSV ne sadrži nijednog studenta.");
        }
        if (records.size() - 1 > maxRows) {
            throw invalid("CSV može sadržati najviše " + maxRows + " studenata.");
        }
        List<CreateStudentRequest> students = new ArrayList<>();
        for (int index = 1; index < records.size(); index++) {
            CsvRecord record = records.get(index);
            if (record.values().size() != HEADER.size()) {
                throw row(record.line(), "red", "očekivano je tačno šest polja");
            }
            List<String> value = record.values();
            students.add(new CreateStudentRequest(value.get(0), value.get(1), value.get(2), value.get(3),
                    value.get(4), value.get(5), null, null, null, true));
        }
        return students;
    }

    private List<CsvRecord> records(String text) {
        List<CsvRecord> records = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        boolean closedQuote = false;
        int line = 1;
        int recordLine = 1;
        for (int index = 0; index < text.length(); index++) {
            char current = text.charAt(index);
            if (quoted) {
                if (current == '"') {
                    if (index + 1 < text.length() && text.charAt(index + 1) == '"') {
                        field.append('"');
                        index++;
                    } else {
                        quoted = false;
                        closedQuote = true;
                    }
                } else {
                    field.append(current);
                    if (current == '\n') line++;
                }
                continue;
            }
            if (closedQuote && current != ',' && current != '\r' && current != '\n') {
                throw row(recordLine, "CSV", "neočekivan znak poslije navodnika");
            }
            if (current == '"') {
                if (field.length() != 0) throw row(recordLine, "CSV", "navodnik mora početi polje");
                quoted = true;
            } else if (current == ',') {
                row.add(field.toString());
                field.setLength(0);
                closedQuote = false;
            } else if (current == '\r' || current == '\n') {
                row.add(field.toString());
                field.setLength(0);
                if (!(row.size() == 1 && row.get(0).isEmpty())) records.add(new CsvRecord(recordLine, List.copyOf(row)));
                row.clear();
                closedQuote = false;
                if (current == '\r' && index + 1 < text.length() && text.charAt(index + 1) == '\n') index++;
                line++;
                recordLine = line;
            } else {
                field.append(current);
            }
        }
        if (quoted) throw row(recordLine, "CSV", "navodnik nije zatvoren");
        if (field.length() > 0 || !row.isEmpty()) {
            row.add(field.toString());
            records.add(new CsvRecord(recordLine, List.copyOf(row)));
        }
        return records;
    }

    static StudentAdminException row(int row, String field, String reason) {
        return invalid("Red " + row + ", polje " + field + ": " + reason + ".");
    }

    private static StudentAdminException invalid(String message) {
        return new StudentAdminException(HttpStatus.BAD_REQUEST, message);
    }

    private record CsvRecord(int line, List<String> values) {
    }
}
