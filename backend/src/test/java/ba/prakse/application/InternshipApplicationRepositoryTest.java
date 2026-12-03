package ba.prakse.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.util.ReflectionTestUtils;

class InternshipApplicationRepositoryTest {
    private final InternshipApplicationRepository repository =
            new InternshipApplicationRepository(mock(JdbcClient.class));

    @Test
    void missingPlacementRemainsNullWhenDecisionDateIsPresent() throws Exception {
        ResultSet resultSet = decidedApplication();
        when(resultSet.getObject("placement_id", Long.class)).thenReturn(null);

        ApplicationRow row = ReflectionTestUtils.invokeMethod(repository, "mapRow", resultSet, 0);

        assertThat(row.decisionAt()).isNotNull();
        assertThat(row.placementId()).isNull();
    }

    @Test
    void existingPlacementKeepsItsIdentifier() throws Exception {
        ResultSet resultSet = decidedApplication();
        when(resultSet.getObject("placement_id", Long.class)).thenReturn(42L);

        ApplicationRow row = ReflectionTestUtils.invokeMethod(repository, "mapRow", resultSet, 0);

        assertThat(row.placementId()).isEqualTo(42L);
    }

    private ResultSet decidedApplication() throws Exception {
        ResultSet resultSet = mock(ResultSet.class);
        when(resultSet.getObject("decision_at", LocalDateTime.class))
                .thenReturn(LocalDateTime.of(2026, 11, 17, 12, 0));
        return resultSet;
    }
}
