package ba.prakse.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CompanyPasswordController.class)
@Import({SecurityConfiguration.class, JsonApiResponseWriter.class})
class CompanyPasswordTest {
    @Autowired MockMvc mvc;
    @MockBean AuthenticationProvider authenticationProvider;
    @MockBean AuthResponseService authResponseService;
    @MockBean(answer = Answers.RETURNS_DEEP_STUBS) JdbcClient jdbc;
    @Autowired PasswordEncoder encoder;

    @SuppressWarnings("unchecked")
    @Test
    void passwordChangesRequireCompanyAndCsrfAndValidateInput() throws Exception {
        String hash = encoder.encode("Originalna123");
        AccountPrincipal company = new AccountPrincipal(17, "company", hash, AccountRole.COMPANY, true);
        when(jdbc.sql(anyString()).param(eq("accountId"), eq(17L)).query(any(RowMapper.class)).optional())
                .thenReturn(Optional.of(true));
        when(jdbc.sql(anyString()).param(eq("id"), eq(17L)).query(String.class).optional())
                .thenReturn(Optional.of(hash));
        String valid = "{\"currentPassword\":\"Originalna123\",\"newPassword\":\"NovaLozinka123\"}";
        mvc.perform(post("/api/company/password").with(user(company)).contentType(MediaType.APPLICATION_JSON).content(valid))
                .andExpect(status().isForbidden());
        AccountPrincipal student = new AccountPrincipal(17, "student", hash, AccountRole.STUDENT, true);
        mvc.perform(post("/api/company/password").with(user(student)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(valid))
                .andExpect(status().isForbidden());
        for (String body : new String[] {
                "{\"currentPassword\":\"pogresna\",\"newPassword\":\"NovaLozinka123\"}",
                "{\"currentPassword\":\"Originalna123\",\"newPassword\":\"kratka\"}",
                "{\"currentPassword\":null,\"newPassword\":\"NovaLozinka123\"}",
                "{\"currentPassword\":\"" + "x".repeat(73) + "\",\"newPassword\":\"NovaLozinka123\"}"
        }) {
            mvc.perform(post("/api/company/password").with(user(company)).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/company/password").with(user(company)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(valid))
                .andExpect(status().isNoContent());
        verify(jdbc, atLeastOnce()).sql(contains("UPDATE account SET password_hash"));
        assertThat(encoder.matches("Originalna123", hash)).isTrue();
    }
}
