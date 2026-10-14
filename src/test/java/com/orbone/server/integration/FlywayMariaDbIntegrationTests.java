package com.orbone.server.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.orbone.server.support.integration.MariaDbIntegrationTest;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class FlywayMariaDbIntegrationTests extends MariaDbIntegrationTest {

  @Autowired private Flyway flyway;
  @Autowired private JdbcTemplate jdbcTemplate;

  @Test
  void appliesAllMigrationsAndValidatesTheCurrentSchema() {
    List<String> appliedVersions =
        jdbcTemplate.queryForList(
            "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank",
            String.class);

    assertThat(appliedVersions)
        .containsExactly("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11");
    assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("11");
    assertThat(jdbcTemplate.queryForList("SHOW TABLES", String.class))
        .contains("user", "problem", "problem_solution", "problem_set", "practice");
    assertThat(
            jdbcTemplate.queryForObject(
                """
                SELECT DELETE_RULE
                FROM information_schema.REFERENTIAL_CONSTRAINTS
                WHERE CONSTRAINT_SCHEMA = DATABASE()
                  AND CONSTRAINT_NAME = 'fk_problem_solution_user'
                """,
                String.class))
        .isEqualTo("CASCADE");
  }
}
