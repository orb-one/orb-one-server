package com.orbone.server.integration;

import static com.orbone.server.support.fixture.UserAccountFixture.admin;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.entity.Problem;
import com.orbone.server.problem.repository.ProblemRepository;
import com.orbone.server.support.integration.MariaDbIntegrationTest;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class ProblemCatalogMariaDbIntegrationTests extends MariaDbIntegrationTest {

  private static final String ADMIN_ID = "31000000-0000-0000-0000-000000000001";

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;
  @Autowired private UserAccountRepository userAccountRepository;
  @Autowired private ProblemRepository problemRepository;
  @Autowired private JdbcTemplate jdbcTemplate;

  @BeforeEach
  @AfterEach
  void clearDatabase() {
    problemRepository.deleteAll();
    userAccountRepository.deleteAll();
  }

  @Test
  void adminUpdateProblemPersistsEveryChangedField() throws Exception {
    UUID problemId = UUID.randomUUID();
    userAccountRepository.saveAndFlush(admin(ADMIN_ID));
    problemRepository.saveAndFlush(
        new Problem(
            problemId,
            ProblemProvider.BOJ,
            "1000",
            "A+B",
            "https://www.acmicpc.net/problem/1000",
            "BRONZE_5"));

    mockMvc
        .perform(
            put("/admin/problems/{problemId}", problemId)
                .cookie(new Cookie("access_token", jwtProvider.createAccessToken(ADMIN_ID)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "provider": "SWEA",
                      "externalProblemId": "1204",
                      "name": "최빈수 구하기",
                      "url": "https://swexpertacademy.com/main/code/problem/problemDetail.do?contestProbId=1204",
                      "difficulty": "D2"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.provider").value("SWEA"))
        .andExpect(jsonPath("$.externalProblemId").value("1204"))
        .andExpect(jsonPath("$.name").value("최빈수 구하기"))
        .andExpect(jsonPath("$.difficulty").value("D2"));

    ProblemRow persisted =
        jdbcTemplate.queryForObject(
            """
            SELECT provider, external_problem_id, name, url, difficulty
            FROM problem
            WHERE problem_id = ?
            """,
            (resultSet, rowNumber) ->
                new ProblemRow(
                    resultSet.getString("provider"),
                    resultSet.getString("external_problem_id"),
                    resultSet.getString("name"),
                    resultSet.getString("url"),
                    resultSet.getString("difficulty")),
            problemId.toString());

    assertThat(persisted)
        .isEqualTo(
            new ProblemRow(
                "SWEA",
                "1204",
                "최빈수 구하기",
                "https://swexpertacademy.com/main/code/problem/problemDetail.do?contestProbId=1204",
                "D2"));
  }

  private record ProblemRow(
      String provider, String externalProblemId, String name, String url, String difficulty) {}
}
