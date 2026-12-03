package ba.prakse.technology;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

// Ovdje čitam tehnologije iz zajedničkog kataloga u bazi.
@Repository
public class TechnologyRepository {

    private final JdbcClient jdbcClient;

    public TechnologyRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<TechnologySummary> findAll() {
        return jdbcClient.sql("""
                        SELECT technology_id, technology_name
                        FROM technology
                        ORDER BY technology_name, technology_id
                        """)
                .query((resultSet, rowNumber) -> new TechnologySummary(
                        resultSet.getLong("technology_id"),
                        resultSet.getString("technology_name")
                ))
                .list();
    }
}
