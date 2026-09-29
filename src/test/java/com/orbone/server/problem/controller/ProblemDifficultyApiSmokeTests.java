package com.orbone.server.problem.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.practice.dto.PracticeAddProblemsRequest;
import com.orbone.server.practice.dto.PracticeCreateRequest;
import com.orbone.server.practice.service.PracticeService;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problemset.dto.ProblemSetAddProblemsRequest;
import com.orbone.server.problemset.dto.ProblemSetCreateRequest;
import com.orbone.server.problemset.service.ProblemSetService;
import jakarta.servlet.http.Cookie;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProblemDifficultyApiSmokeTests {

  private static final UUID USER_ID = UUID.fromString("40000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("40000000-0000-0000-0000-000000000002");
  private static final UUID PROBLEM_SET_ID =
      UUID.fromString("40000000-0000-0000-0000-000000000003");
  private static final UUID PRACTICE_ID = UUID.fromString("40000000-0000-0000-0000-000000000004");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;
  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private ProblemSetService problemSetService;
  @MockitoBean private PracticeService practiceService;

  @ParameterizedTest
  @CsvSource({
    "/groups/{groupId}/problem-sets, ProblemSetCreateRequest",
    "/groups/{groupId}/practices, PracticeCreateRequest",
    "/groups/{groupId}/problem-sets/{problemSetId}/problems, ProblemSetAddProblemsRequest",
    "/groups/{groupId}/practices/{practiceId}/problems, PracticeAddProblemsRequest"
  })
  void swaggerExposesRequiredDifficultyForEachRequest(String path, String requestName)
      throws Exception {
    String body =
        mockMvc
            .perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    JsonNode document = objectMapper.readTree(body);
    JsonNode content =
        document.path("paths").path(path).path("post").path("requestBody").path("content");
    assertThat(content.isEmpty()).isFalse();
    for (JsonNode mediaType : content) {
      assertThat(mediaType.path("schema").path("$ref").asText())
          .isEqualTo("#/components/schemas/" + requestName);
    }
    JsonNode schemas = document.path("components").path("schemas");
    assertThat(
            schemas
                .path(requestName)
                .path("properties")
                .path("problems")
                .path("items")
                .path("$ref")
                .asText())
        .isEqualTo("#/components/schemas/ProblemRequest");
    JsonNode problem = schemas.path("ProblemRequest");
    JsonNode difficulty = problem.path("properties").path("difficulty");
    assertThat(difficulty.path("type").asText()).isEqualTo("string");
    assertThat(difficulty.path("example").asText()).isEqualTo("D3");
    assertThat(difficulty.path("description").asText()).contains("난이도");
    assertThat(difficulty.path("maxLength").asInt()).isEqualTo(32);
    assertThat(problem.path("required")).contains(objectMapper.valueToTree("difficulty"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"null", "\"\"", "\"   \"", "\"123456789012345678901234567890123\""})
  void allFourApisRejectInvalidDifficultyBeforeCallingService(String difficulty) throws Exception {
    String[] paths = {
      "/groups/" + GROUP_ID + "/problem-sets",
      "/groups/" + GROUP_ID + "/practices",
      "/groups/" + GROUP_ID + "/problem-sets/" + PROBLEM_SET_ID + "/problems",
      "/groups/" + GROUP_ID + "/practices/" + PRACTICE_ID + "/problems"
    };
    String[] requests = {
      problemSetCreationJson(true),
      practiceCreationJson(true),
      problemsJson(true),
      problemsJson(true)
    };
    for (int i = 0; i < paths.length; i++) {
      mockMvc
          .perform(
              post(paths[i])
                  .cookie(accessCookie())
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(requests[i].replace("\"BRONZE_5\"", difficulty)))
          .andExpect(status().isBadRequest());
    }
    verifyNoInteractions(problemSetService, practiceService);
  }

  @Test
  void problemSetCreationPassesDifficultyToService() throws Exception {
    mockMvc
        .perform(
            post("/groups/{groupId}/problem-sets", GROUP_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(problemSetCreationJson(true)))
        .andExpect(status().isCreated());

    verify(problemSetService)
        .createProblemSet(
            GROUP_ID, USER_ID, new ProblemSetCreateRequest("문제집", List.of(problemRequest())));
  }

  @Test
  void practiceCreationPassesDifficultyToService() throws Exception {
    mockMvc
        .perform(
            post("/groups/{groupId}/practices", GROUP_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(practiceCreationJson(true)))
        .andExpect(status().isCreated());

    verify(practiceService)
        .createPractice(
            GROUP_ID,
            USER_ID,
            new PracticeCreateRequest(
                "연습",
                LocalDateTime.parse("2030-01-01T09:00:00"),
                LocalDateTime.parse("2030-01-01T10:00:00"),
                List.of(problemRequest())));
  }

  @Test
  void addingProblemToProblemSetPassesDifficultyToService() throws Exception {
    mockMvc
        .perform(
            post("/groups/{groupId}/problem-sets/{problemSetId}/problems", GROUP_ID, PROBLEM_SET_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(problemsJson(true)))
        .andExpect(status().isOk());

    verify(problemSetService)
        .addProblems(
            GROUP_ID,
            PROBLEM_SET_ID,
            USER_ID,
            new ProblemSetAddProblemsRequest(List.of(problemRequest())));
  }

  @Test
  void addingProblemToPracticePassesDifficultyToService() throws Exception {
    mockMvc
        .perform(
            post("/groups/{groupId}/practices/{practiceId}/problems", GROUP_ID, PRACTICE_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(problemsJson(true)))
        .andExpect(status().isOk());

    verify(practiceService)
        .addProblems(
            GROUP_ID,
            PRACTICE_ID,
            USER_ID,
            new PracticeAddProblemsRequest(List.of(problemRequest())));
  }

  @Test
  void allFourApisRejectMissingDifficulty() throws Exception {
    mockMvc
        .perform(
            post("/groups/{groupId}/problem-sets", GROUP_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(problemSetCreationJson(false)))
        .andExpect(status().isBadRequest());
    mockMvc
        .perform(
            post("/groups/{groupId}/practices", GROUP_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(practiceCreationJson(false)))
        .andExpect(status().isBadRequest());
    mockMvc
        .perform(
            post("/groups/{groupId}/problem-sets/{problemSetId}/problems", GROUP_ID, PROBLEM_SET_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(problemsJson(false)))
        .andExpect(status().isBadRequest());
    mockMvc
        .perform(
            post("/groups/{groupId}/practices/{practiceId}/problems", GROUP_ID, PRACTICE_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(problemsJson(false)))
        .andExpect(status().isBadRequest());
  }

  private String problemSetCreationJson(boolean includeDifficulty) {
    return "{\"name\":\"문제집\",\"problems\":" + problemArrayJson(includeDifficulty) + "}";
  }

  private String practiceCreationJson(boolean includeDifficulty) {
    return "{\"title\":\"연습\",\"startDate\":\"2030-01-01T09:00:00\","
        + "\"endDate\":\"2030-01-01T10:00:00\",\"problems\":"
        + problemArrayJson(includeDifficulty)
        + "}";
  }

  private String problemsJson(boolean includeDifficulty) {
    return "{\"problems\":" + problemArrayJson(includeDifficulty) + "}";
  }

  private String problemArrayJson(boolean includeDifficulty) {
    String difficulty = includeDifficulty ? ",\"difficulty\":\"BRONZE_5\"" : "";
    return "[{\"provider\":\"BOJ\",\"externalProblemId\":\"1000\","
        + "\"name\":\"A+B\",\"url\":\"https://www.acmicpc.net/problem/1000\""
        + difficulty
        + "}]";
  }

  private ProblemRequest problemRequest() {
    return new ProblemRequest(
        ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", "BRONZE_5");
  }

  private Cookie accessCookie() {
    return new Cookie("access_token", jwtProvider.createAccessToken(USER_ID.toString()));
  }
}
