package ba.prakse.weeklylog;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ba.prakse.auth.AccountPrincipal;
import ba.prakse.auth.AccountRole;
import ba.prakse.auth.AuthResponseService;
import ba.prakse.auth.JsonApiResponseWriter;
import ba.prakse.auth.SecurityConfiguration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = PlacementLogController.class)
@Import({SecurityConfiguration.class, JsonApiResponseWriter.class})
class PlacementLogMvcTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WeeklyLogRepository repository;
    @MockBean
    private AuthenticationProvider authenticationProvider;
    @MockBean
    private AuthResponseService authResponseService;
    @MockBean(answer = Answers.RETURNS_DEEP_STUBS)
    private JdbcClient jdbcClient;

    @Test
    void bindsExistingQParameterForCompanyPlacementSearch() throws Exception {
        AccountPrincipal company = new AccountPrincipal(44L, "company", "hash", AccountRole.COMPANY, true);
        when(repository.placements(44L, "COMPANY", "Ana", 20, 0)).thenReturn(List.of());
        when(repository.countPlacements(44L, "COMPANY", "Ana")).thenReturn(0L);
        when(jdbcClient.sql(anyString()).param(eq("accountId"), eq(44L))
                .query(org.mockito.ArgumentMatchers.any(org.springframework.jdbc.core.RowMapper.class)).optional())
                .thenReturn(java.util.Optional.of(true));

        mockMvc.perform(get("/api/company/placements?q=Ana").with(user(company)))
                .andExpect(status().isOk());

        verify(repository).placements(eq(44L), eq("COMPANY"), eq("Ana"), eq(20), eq(0L));
        verify(repository).countPlacements(44L, "COMPANY", "Ana");
    }
}
