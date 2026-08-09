package com.orbone.server.support.integration;

import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MariaDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** MariaDB와 Flyway를 사용하는 db 프로필 통합 테스트의 공통 베이스. */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("db")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class MariaDbIntegrationTest {

  @Container
  private static final MariaDBContainer<?> MARIADB =
      new MariaDBContainer<>("mariadb:10.11")
          .withDatabaseName("orbone_test")
          .withUsername("orbone")
          .withPassword("orbone-test-only");

  @DynamicPropertySource
  static void configureDataSource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", MARIADB::getJdbcUrl);
    registry.add("spring.datasource.username", MARIADB::getUsername);
    registry.add("spring.datasource.password", MARIADB::getPassword);
  }
}
