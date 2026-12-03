package ba.prakse.studentadmin;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ba.prakse.auth.AccountPrincipal;
import ba.prakse.auth.AccountRole;
import ba.prakse.auth.AuthResponseService;
import ba.prakse.auth.JsonApiResponseWriter;
import ba.prakse.auth.SecurityConfiguration;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.test.web.servlet.MockMvc;
import java.util.Optional;

@WebMvcTest(StudentAdminController.class)
@Import({SecurityConfiguration.class, JsonApiResponseWriter.class})
class StudentAdminMvcTest {
    @Autowired MockMvc mockMvc;
    @MockBean StudentAdminService service;
    @MockBean StudentCsvParser parser;
    @MockBean AuthenticationProvider authenticationProvider;
    @MockBean AuthResponseService authResponseService;
    @MockBean(answer = Answers.RETURNS_DEEP_STUBS) JdbcClient jdbcClient;

    @Test
    void createRequiresFacultyRoleAndCsrf() throws Exception {
        validSession(5L);
        String body = "{\"username\":\"student\",\"password\":\"Lozinka123\","
                + "\"indexNumber\":\"1\",\"firstName\":\"Ana\",\"lastName\":\"Anić\","
                + "\"email\":\"ana@example.test\"}";
        mockMvc.perform(post("/api/faculty/students").with(user(principal(5, AccountRole.FACULTY)))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/faculty/students").with(user(principal(5, AccountRole.STUDENT))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteAcceptsFacultyWithCsrf() throws Exception {
        validSession(5L);
        mockMvc.perform(delete("/api/faculty/students/9")
                        .with(user(principal(5, AccountRole.FACULTY))).with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    void missingCsvFileReturnsCsvMessage() throws Exception {
        validSession(5L);

        mockMvc.perform(multipart("/api/faculty/students/import")
                        .with(user(principal(5, AccountRole.FACULTY))).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("CSV datoteka je obavezna."));
    }

    private AccountPrincipal principal(long id, AccountRole role) {
        return new AccountPrincipal(id, role.name().toLowerCase(), "hash", role, true);
    }

    @SuppressWarnings("unchecked")
    private void validSession(long accountId) {
        when(jdbcClient.sql(anyString()).param(eq("accountId"), eq(accountId))
                .query(org.mockito.ArgumentMatchers.any(RowMapper.class)).optional())
                .thenReturn(Optional.of(true));
    }
}
