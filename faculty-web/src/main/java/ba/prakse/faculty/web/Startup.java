package ba.prakse.faculty.web;

import ba.prakse.faculty.api.BackendClient;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.io.InputStream;
import java.time.Duration;
import java.util.Properties;

// Ovdje pri pokretanju portala podešavam klijent koji poziva backend.
@WebListener
public class Startup implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent event) {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("faculty-web.properties")) {
            Properties properties = new Properties();
            properties.load(input);
            String backendUrl = System.getenv().getOrDefault("PRAKSE_BACKEND_URL", properties.getProperty("backend.base-url"));
            event.getServletContext().setAttribute("api", new BackendClient(
                    backendUrl,
                    Duration.ofMillis(Long.parseLong(properties.getProperty("backend.request-timeout-ms")))));
            event.getServletContext().setAttribute("demoLoginEnabled",
                    Boolean.parseBoolean(System.getenv("PRAKSE_DEMO_LOGIN")));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
