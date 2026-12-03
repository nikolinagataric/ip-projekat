package ba.prakse.studentcv;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ba.prakse.auth.AuthResponseService;
import ba.prakse.auth.JsonApiResponseWriter;
import ba.prakse.auth.SecurityConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;

@WebMvcTest(controllers = StudentCvController.class)
@Import({SecurityConfiguration.class, JsonApiResponseWriter.class})
class StudentCvSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StudentCvService studentCvService;

    @MockBean
    private StudentPhotoService studentPhotoService;

    @MockBean
    private StudentCvPdfService studentCvPdfService;

    @MockBean
    private AuthenticationProvider authenticationProvider;

    @MockBean
    private AuthResponseService authResponseService;

    @MockBean
    private JdbcClient jdbcClient;

    @Test
    void cvRequiresStudentAuthentication() throws Exception {
        mockMvc.perform(get("/api/student/cv"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Authentication required"));
    }

    @Test
    void facultyCannotReadStudentCv() throws Exception {
        mockMvc.perform(get("/api/student/cv").with(user("faculty").roles("FACULTY")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Access denied"));
    }

    @Test
    void studentMutationWithoutCsrfIsRejected() throws Exception {
        mockMvc.perform(post("/api/student/cv/skills")
                        .with(user("student").roles("STUDENT"))
                        .contentType("application/json")
                        .content("{\"skillName\":\"Java\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Access denied"));
    }

    @Test
    void photoRequiresStudentAuthentication() throws Exception {
        mockMvc.perform(get("/api/student/cv/photo"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Authentication required"));
    }

    @Test
    void pdfRequiresStudentAuthentication() throws Exception {
        mockMvc.perform(get("/api/student/cv/pdf"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Authentication required"));
    }

    @Test
    void facultyCannotDownloadStudentPdf() throws Exception {
        mockMvc.perform(get("/api/student/cv/pdf").with(user("faculty").roles("FACULTY")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Access denied"));
    }

    @Test
    void facultyCannotUploadStudentPhoto() throws Exception {
        mockMvc.perform(multipart("/api/student/cv/photo")
                        .file(new MockMultipartFile("file", "photo.png", "image/png", new byte[] {1}))
                        .with(user("faculty").roles("FACULTY"))
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        }))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Access denied"));
    }

    @Test
    void photoUploadWithoutCsrfIsRejected() throws Exception {
        mockMvc.perform(multipart("/api/student/cv/photo")
                        .file(new MockMultipartFile("file", "photo.png", "image/png", new byte[] {1}))
                        .with(user("student").roles("STUDENT"))
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        }))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Access denied"));
    }
}
