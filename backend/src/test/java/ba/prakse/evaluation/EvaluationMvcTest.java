package ba.prakse.evaluation;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

@WebMvcTest(controllers = {
        CompanyEvaluationController.class,
        FacultyEvaluationController.class,
        StudentEvaluationController.class
})
@Import({SecurityConfiguration.class, JsonApiResponseWriter.class})
class EvaluationMvcTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EvaluationService service;
    @MockBean
    private AuthenticationProvider authenticationProvider;
    @MockBean
    private AuthResponseService authResponseService;
    @MockBean(answer = Answers.RETURNS_DEEP_STUBS)
    private JdbcClient jdbcClient;

    @Test
    void companyScaleAcceptsBothBoundaries() throws Exception {
        AccountPrincipal company = principal(44L, AccountRole.COMPANY);
        validSession(44L);

        mockMvc.perform(put("/api/company/placements/8/evaluation")
                        .with(user(company)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"grade\":1,\"comment\":\"Početna granica\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/company/placements/8/evaluation")
                        .with(user(company)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"grade\":5,\"comment\":\"Završna granica\"}"))
                .andExpect(status().isOk());

        verify(service, times(2)).saveCompany(eq(44L), eq(8L), any(CompanyEvaluationRequest.class));
    }

    @Test
    void rejectsInvalidCompanyGradesAndBlankComment() throws Exception {
        AccountPrincipal company = principal(44L, AccountRole.COMPANY);
        validSession(44L);

        for (String body : new String[] {
                "{\"grade\":0,\"comment\":\"Komentar\"}",
                "{\"grade\":6,\"comment\":\"Komentar\"}",
                "{\"grade\":4,\"comment\":\"   \"}"
        }) {
            mockMvc.perform(put("/api/company/placements/8/evaluation")
                            .with(user(company)).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void facultyScaleAcceptsBoundariesAndRejectsOutsideValues() throws Exception {
        AccountPrincipal faculty = principal(55L, AccountRole.FACULTY);
        validSession(55L);

        for (int grade : new int[] {5, 10}) {
            mockMvc.perform(put("/api/faculty/placements/8/evaluation")
                            .with(user(faculty)).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"grade\":" + grade + ",\"comment\":null}"))
                    .andExpect(status().isOk());
        }
        for (int grade : new int[] {4, 11}) {
            mockMvc.perform(put("/api/faculty/placements/8/evaluation")
                            .with(user(faculty)).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"grade\":" + grade + "}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void writeRequiresCorrectRoleAndCsrf() throws Exception {
        validSession(44L);
        String body = "{\"grade\":5,\"comment\":\"Komentar\"}";

        mockMvc.perform(put("/api/company/placements/8/evaluation")
                        .with(user(principal(44L, AccountRole.COMPANY)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/company/placements/8/evaluation")
                        .with(user(principal(44L, AccountRole.STUDENT))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    private AccountPrincipal principal(long accountId, AccountRole role) {
        return new AccountPrincipal(accountId, role.name().toLowerCase(), "hash", role, true);
    }

    @SuppressWarnings("unchecked")
    private void validSession(long accountId) {
        when(jdbcClient.sql(anyString()).param(eq("accountId"), eq(accountId))
                .query(any(RowMapper.class)).optional()).thenReturn(java.util.Optional.of(true));
    }
}
