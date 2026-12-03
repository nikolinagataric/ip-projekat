package ba.prakse.recommendation;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ba.prakse.auth.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RecommendationController.class)
@Import({SecurityConfiguration.class, JsonApiResponseWriter.class})
class RecommendationSecurityTest {
    @Autowired MockMvc mvc;
    @MockBean RecommendationService service;
    @MockBean AuthenticationProvider authenticationProvider;
    @MockBean AuthResponseService authResponseService;
    @MockBean(answer = Answers.RETURNS_DEEP_STUBS) JdbcClient jdbc;

    @Test
    @SuppressWarnings("unchecked")
    void requiresStudentRoleCsrfAndUsesSessionAccount() throws Exception {
        when(jdbc.sql(anyString()).param(eq("accountId"), anyLong())
                .query(any(RowMapper.class)).optional()).thenReturn(Optional.of(true));
        when(service.recommend(73L)).thenReturn(List.of());

        mvc.perform(post("/api/student/recommendations").with(csrf())).andExpect(status().isUnauthorized());
        for (AccountRole role : List.of(AccountRole.COMPANY, AccountRole.FACULTY)) {
            mvc.perform(post("/api/student/recommendations").with(user(principal(73, role))).with(csrf()))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(post("/api/student/recommendations").with(user(principal(73, AccountRole.STUDENT))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/student/recommendations").with(user(principal(73, AccountRole.STUDENT))).with(csrf()))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().json("[]"));
        verify(service).recommend(73);
        verifyNoMoreInteractions(service);
    }

    private AccountPrincipal principal(long id, AccountRole role) {
        return new AccountPrincipal(id, "test", "hash", role, true);
    }
}
