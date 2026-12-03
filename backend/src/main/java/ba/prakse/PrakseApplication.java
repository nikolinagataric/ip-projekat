package ba.prakse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Odavde pokrećem zajednički Spring Boot backend.
@SpringBootApplication
public class PrakseApplication {

    public static void main(String[] args) {
        SpringApplication.run(PrakseApplication.class, args);
    }
}
