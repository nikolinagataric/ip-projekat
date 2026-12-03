package ba.prakse.internship;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.io.StringReader;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.xml.sax.InputSource;

class InternshipRssControllerTest {
    @Test
    void producesEscapedRssFromAvailableStudentQuery() throws Exception {
        InternshipRepository repository = mock(InternshipRepository.class);
        LocalDate today = LocalDate.of(2026, 11, 16);
        when(repository.findStudentPage(null, null, null, today, 100, 0)).thenReturn(List.of(
                new InternshipBrowseRow(42, "Java & <web>", 1, "A & B", "Opis <test>", today,
                        today.plusDays(10), today, null, null, "PUBLISHED", true,
                        LocalDateTime.of(2026, 11, 15, 12, 0), null, null)));
        var controller = new InternshipRssController(repository,
                Clock.fixed(Instant.parse("2026-11-16T12:00:00Z"), ZoneId.of("Europe/Sarajevo")),
                "http://localhost:5173/");

        var response = controller.feed();
        var document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new InputSource(new StringReader(response.getBody())));
        assertThat(response.getHeaders().getContentType().toString()).contains("application/rss+xml", "UTF-8");
        assertThat(document.getElementsByTagName("title").item(1).getTextContent()).isEqualTo("Java & <web>");
        assertThat(document.getElementsByTagName("guid").item(0).getTextContent()).isEqualTo("internship-42");
        assertThat(document.getElementsByTagName("pubDate").item(0).getTextContent()).contains("2026");
        verify(repository).findStudentPage(null, null, null, today, 100, 0);
    }

    @Test
    void emptyFeedIsValidXml() throws Exception {
        InternshipRepository repository = mock(InternshipRepository.class);
        when(repository.findStudentPage(any(), any(), any(), any(), anyInt(), anyLong())).thenReturn(List.of());
        var controller = new InternshipRssController(repository, Clock.systemUTC(), "http://localhost:5173/");
        var document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new InputSource(new StringReader(controller.feed().getBody())));
        assertThat(document.getDocumentElement().getAttribute("version")).isEqualTo("2.0");
        assertThat(document.getElementsByTagName("item").getLength()).isZero();
    }
}
