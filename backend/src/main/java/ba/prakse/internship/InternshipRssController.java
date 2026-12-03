package ba.prakse.internship;

import java.io.StringWriter;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// Ovdje dostupne oglase pretvaram u RSS 2.0 XML i vraćam ih preko javne rute /api/rss.
@RestController
public class InternshipRssController {
    private final InternshipRepository repository;
    private final Clock clock;
    private final String studentPage;

    public InternshipRssController(InternshipRepository repository, Clock internshipClock,
            @Value("${app.rss.student-page-url}") String studentPage) {
        URI uri = URI.create(studentPage);
        if (!uri.isAbsolute() || uri.getHost() == null || uri.getUserInfo() != null
                || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException("RSS student page URL must be an absolute HTTP(S) URL");
        }
        this.repository = repository;
        this.clock = internshipClock;
        this.studentPage = studentPage;
    }

    @GetMapping(value = "/api/rss", produces = "application/rss+xml;charset=UTF-8")
    public ResponseEntity<String> feed() throws XMLStreamException {
        StringWriter output = new StringWriter();
        XMLStreamWriter xml = XMLOutputFactory.newFactory().createXMLStreamWriter(output);
        xml.writeStartDocument("UTF-8", "1.0");
        xml.writeStartElement("rss");
        xml.writeAttribute("version", "2.0");
        xml.writeStartElement("channel");
        element(xml, "title", "Dostupne studentske prakse");
        element(xml, "link", studentPage);
        element(xml, "description", "Objavljene prakse dostupne za prijavu.");
        LocalDate today = LocalDate.now(clock);
        int offset = 0;
        List<InternshipBrowseRow> rows;
        do {
            rows = repository.findStudentPage(null, null, null, today, 100, offset);
            for (InternshipBrowseRow row : rows) {
                xml.writeStartElement("item");
                element(xml, "title", row.title());
                element(xml, "link", studentPage);
                element(xml, "description", row.companyName() + " — " + row.description()
                        + " Period: " + row.periodStartDate() + " – " + row.periodEndDate()
                        + "; rok prijave: " + row.applicationDeadline() + ".");
                xml.writeStartElement("guid");
                xml.writeAttribute("isPermaLink", "false");
                xml.writeCharacters("internship-" + row.internshipId());
                xml.writeEndElement();
                element(xml, "pubDate", DateTimeFormatter.RFC_1123_DATE_TIME.format(row.publishedAt().atZone(ZoneOffset.UTC)));
                xml.writeEndElement();
            }
            offset += rows.size();
        } while (rows.size() == 100);
        xml.writeEndElement();
        xml.writeEndElement();
        xml.writeEndDocument();
        xml.close();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/rss+xml;charset=UTF-8"))
                .body(output.toString());
    }

    private void element(XMLStreamWriter xml, String name, String value) throws XMLStreamException {
        xml.writeStartElement(name);
        xml.writeCharacters(value);
        xml.writeEndElement();
    }
}
