package ba.prakse.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.simple.JdbcClient;

class EvaluationRepositoryTest {
    private JdbcClient jdbc;
    private JdbcClient.StatementSpec statement;
    private EvaluationRepository repository;

    @BeforeEach
    void setUp() {
        jdbc = mock(JdbcClient.class);
        statement = mock(JdbcClient.StatementSpec.class);
        when(jdbc.sql(anyString())).thenReturn(statement);
        when(statement.param(anyString(), any())).thenReturn(statement);
        repository = new EvaluationRepository(jdbc);
    }

    @Test
    void companySaveUsesAtomicUpsertAndPreservesCreatedAt() throws IOException {
        LocalDateTime firstWrite = LocalDateTime.of(2026, 11, 16, 10, 0);
        LocalDateTime update = firstWrite.plusHours(1);

        repository.saveCompany(17L, 4, "Prvi komentar", firstWrite);
        repository.saveCompany(17L, 5, "Izmijenjen komentar", update);

        String sql = capturedSql(2);
        assertThat(sql)
                .contains("ON DUPLICATE KEY UPDATE")
                .contains("updated_at = VALUES(updated_at)")
                .doesNotContain("created_at = VALUES(created_at)");
        assertThat(schema()).contains("CONSTRAINT uq_company_evaluation_placement UNIQUE (placement_id)");
        verify(statement, times(2)).update();
    }

    @Test
    void facultySaveUsesAtomicUpsertAndPreservesCreatedAt() throws IOException {
        repository.saveFaculty(21L, 9, null, LocalDateTime.of(2026, 11, 16, 12, 0));

        String sql = capturedSql(1);
        assertThat(sql)
                .contains("ON DUPLICATE KEY UPDATE")
                .contains("updated_at = VALUES(updated_at)")
                .doesNotContain("created_at = VALUES(created_at)");
        assertThat(schema()).contains("CONSTRAINT uq_faculty_evaluation_placement UNIQUE (placement_id)");
        verify(statement).update();
    }

    private String capturedSql(int calls) {
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc, times(calls)).sql(sql.capture());
        return sql.getAllValues().get(0);
    }

    private String schema() throws IOException {
        try (var input = getClass().getResourceAsStream("/db/migration/V1__create_schema.sql")) {
            assertThat(input).isNotNull();
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
