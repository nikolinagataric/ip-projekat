package ba.prakse.studentadmin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class StudentCsvParserTest {
    private final StudentCsvParser parser = new StudentCsvParser(1024 * 1024, 1000);

    @Test
    void readsBomQuotesCommasAndDiacritics() {
        String csv = "\uFEFFusername,password,indexNumber,firstName,lastName,email\r\n"
                + "student1,Lozinka123,2025/1,Željka,Živković,zeljka@example.test\r\n"
                + "student2,Lozinka456,2025/2,\"Ana, Marija\",Ivić,ana@example.test\r\n";

        var result = parser.parse(file(csv));

        assertThat(result).hasSize(2);
        assertThat(result.get(0).firstName()).isEqualTo("Željka");
        assertThat(result.get(1).firstName()).isEqualTo("Ana, Marija");
    }

    @Test
    void reportsPhysicalRowWithoutExposingPassword() {
        String csv = "username,password,indexNumber,firstName,lastName,email\n"
                + "student1,VeomaTajnaLozinka,2025/1,Ana,Ivić\n";

        assertThatThrownBy(() -> parser.parse(file(csv)))
                .isInstanceOf(StudentAdminException.class)
                .hasMessageContaining("Red 2")
                .hasMessageNotContaining("VeomaTajnaLozinka");
    }

    @Test
    void enforcesRowLimit() {
        StudentCsvParser limited = new StudentCsvParser(1024, 1);
        String csv = "username,password,indexNumber,firstName,lastName,email\n"
                + "student1,Lozinka123,1,A,A,a@example.test\n"
                + "student2,Lozinka456,2,B,B,b@example.test\n";

        assertThatThrownBy(() -> limited.parse(file(csv)))
                .isInstanceOf(StudentAdminException.class)
                .hasMessageContaining("najviše 1");
    }

    private MockMultipartFile file(String text) {
        return new MockMultipartFile("file", "students.csv", "text/csv", text.getBytes(StandardCharsets.UTF_8));
    }
}
