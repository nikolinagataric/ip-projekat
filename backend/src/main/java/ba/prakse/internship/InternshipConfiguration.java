package ba.prakse.internship;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Ovdje podešavam korišćenje zone Europe/Sarajevo za računanje današnjih rokova.
@Configuration
public class InternshipConfiguration {

    @Bean
    Clock internshipClock() {
        return Clock.system(ZoneId.of("Europe/Sarajevo"));
    }
}
