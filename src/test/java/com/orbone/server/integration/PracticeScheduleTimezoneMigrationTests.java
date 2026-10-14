package com.orbone.server.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.MariaDBContainer;

class PracticeScheduleTimezoneMigrationTests {

  private static final String LEGACY_PRACTICE_ID = "10000000-0000-4000-8000-000000000001";
  private static final String UTC_PRACTICE_ID = "10000000-0000-4000-8000-000000000002";
  private static final String INVALID_PRACTICE_ID = "10000000-0000-4000-8000-000000000003";

  @Test
  void convertsOnlyValidLegacyKstDateBoundariesToUtc() {
    try (MariaDBContainer<?> mariaDb =
        new MariaDBContainer<>("mariadb:10.11")
            .withDatabaseName("orbone_migration_test")
            .withUsername("orbone")
            .withPassword("orbone-test-only")) {
      mariaDb.start();

      Flyway.configure()
          .dataSource(mariaDb.getJdbcUrl(), mariaDb.getUsername(), mariaDb.getPassword())
          .target("10")
          .load()
          .migrate();

      JdbcTemplate jdbcTemplate =
          new JdbcTemplate(
              new DriverManagerDataSource(
                  mariaDb.getJdbcUrl(), mariaDb.getUsername(), mariaDb.getPassword()));
      insertFixture(jdbcTemplate);

      Flyway.configure()
          .dataSource(mariaDb.getJdbcUrl(), mariaDb.getUsername(), mariaDb.getPassword())
          .load()
          .migrate();

      assertPracticeTimes(
          jdbcTemplate,
          LEGACY_PRACTICE_ID,
          LocalDateTime.parse("2026-09-27T15:00:00"),
          LocalDateTime.parse("2026-10-04T15:00:00"));
      assertPracticeTimes(
          jdbcTemplate,
          UTC_PRACTICE_ID,
          LocalDateTime.parse("2026-09-27T15:00:00"),
          LocalDateTime.parse("2026-10-04T15:00:00"));
      assertPracticeTimes(
          jdbcTemplate,
          INVALID_PRACTICE_ID,
          LocalDateTime.parse("2026-10-05T00:00:00"),
          LocalDateTime.parse("2026-10-04T23:59:59"));

      List<Map<String, Object>> auditColumns =
          jdbcTemplate.queryForList(
              "SELECT created_at, updated_at FROM practice WHERE id = ?", LEGACY_PRACTICE_ID);
      assertThat(auditColumns).hasSize(1);
      assertThat(auditColumns.get(0)).containsEntry("created_at", timestamp("2026-09-28T06:47:07"));
      assertThat(auditColumns.get(0)).containsEntry("updated_at", timestamp("2026-09-28T06:47:07"));
    }
  }

  private void insertFixture(JdbcTemplate jdbcTemplate) {
    String userId = "20000000-0000-4000-8000-000000000001";
    String groupId = "30000000-0000-4000-8000-000000000001";

    jdbcTemplate.update(
        """
        INSERT INTO `user` (id, username, nickname, hashed_passphrase, created_at, updated_at)
        VALUES (?, 'migration@example.com', 'migration', 'not-a-real-hash', ?, ?)
        """,
        userId,
        timestamp("2026-09-28T06:40:00"),
        timestamp("2026-09-28T06:40:00"));
    jdbcTemplate.update(
        """
        INSERT INTO user_group (id, name, owner_id, created_at, updated_at)
        VALUES (?, 'migration-group', ?, ?, ?)
        """,
        groupId,
        userId,
        timestamp("2026-09-28T06:41:00"),
        timestamp("2026-09-28T06:41:00"));

    insertPractice(
        jdbcTemplate,
        LEGACY_PRACTICE_ID,
        groupId,
        userId,
        "2026-09-28T00:00:00",
        "2026-10-04T23:59:59");
    insertPractice(
        jdbcTemplate,
        UTC_PRACTICE_ID,
        groupId,
        userId,
        "2026-09-27T15:00:00",
        "2026-10-04T15:00:00");
    insertPractice(
        jdbcTemplate,
        INVALID_PRACTICE_ID,
        groupId,
        userId,
        "2026-10-05T00:00:00",
        "2026-10-04T23:59:59");
  }

  private void insertPractice(
      JdbcTemplate jdbcTemplate,
      String practiceId,
      String groupId,
      String userId,
      String startDate,
      String endDate) {
    jdbcTemplate.update(
        """
        INSERT INTO practice
            (id, group_id, name, start_date, end_date, created_by, created_at, updated_at)
        VALUES (?, ?, 'migration-practice', ?, ?, ?, ?, ?)
        """,
        practiceId,
        groupId,
        timestamp(startDate),
        timestamp(endDate),
        userId,
        timestamp("2026-09-28T06:47:07"),
        timestamp("2026-09-28T06:47:07"));
  }

  private void assertPracticeTimes(
      JdbcTemplate jdbcTemplate,
      String practiceId,
      LocalDateTime expectedStart,
      LocalDateTime expectedEnd) {
    Map<String, Object> row =
        jdbcTemplate.queryForMap(
            "SELECT start_date, end_date FROM practice WHERE id = ?", practiceId);

    assertThat(row)
        .containsEntry("start_date", java.sql.Timestamp.valueOf(expectedStart))
        .containsEntry("end_date", java.sql.Timestamp.valueOf(expectedEnd));
  }

  private java.sql.Timestamp timestamp(String value) {
    return java.sql.Timestamp.valueOf(LocalDateTime.parse(value));
  }
}
