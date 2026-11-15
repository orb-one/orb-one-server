package com.orbone.server.problem.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.practice.dto.PracticeAddProblemsRequest;
import com.orbone.server.practice.dto.PracticeCreateRequest;
import com.orbone.server.practice.service.PracticeService;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problemset.dto.ProblemSetAddProblemsRequest;
import com.orbone.server.problemset.dto.ProblemSetCreateRequest;
import com.orbone.server.problemset.dto.ProblemSetNamePatchRequest;
import com.orbone.server.problemset.dto.ProblemSetProblemsPatchRequest;
import com.orbone.server.problemset.service.ProblemSetService;
import jakarta.servlet.http.Cookie;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProblemReferenceApiSmokeTests {

  private static final UUID USER_ID = UUID.fromString("40000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("40000000-0000-0000-0000-000000000002");
  private static final UUID PROBLEM_SET_ID =
      UUID.fromString("40000000-0000-0000-0000-000000000003");
  private static final UUID PRACTICE_ID = UUID.fromString("40000000-0000-0000-0000-000000000004");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private ProblemSetService problemSetService;
  @MockitoBean private PracticeService practiceService;

  @Test
  void problemSetCreationPassesProblemIdsToService() throws Exception {
    UUID problemId = UUID.randomUUID();

    mockMvc
        .perform(
            post("/groups/{groupId}/problem-sets", GROUP_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"문제집\",\"problemIds\":[\"" + problemId + "\"]}"))
        .andExpect(status().isCreated());

    verify(problemSetService)
        .createProblemSet(
            GROUP_ID, USER_ID, new ProblemSetCreateRequest("문제집", List.of(problemId)));
  }

  @Test
  void problemSetCreationKeepsLegacyProblemsBody() throws Exception {
    ProblemRequest problem =
        new ProblemRequest(
            ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", "BRONZE_5");

    mockMvc
        .perform(
            post("/groups/{groupId}/problem-sets", GROUP_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"name\":\"문제집\",\"problems\":[{\"provider\":\"BOJ\","
                        + "\"externalProblemId\":\"1000\",\"name\":\"A+B\","
                        + "\"url\":\"https://www.acmicpc.net/problem/1000\","
                        + "\"difficulty\":\"BRONZE_5\"}]}"))
        .andExpect(status().isCreated());

    verify(problemSetService)
        .createProblemSet(
            GROUP_ID, USER_ID, new ProblemSetCreateRequest("문제집", List.of(problem), null));
  }

  @Test
  void addingProblemToProblemSetPassesProblemIdsToService() throws Exception {
    UUID problemId = UUID.randomUUID();

    mockMvc
        .perform(
            post("/groups/{groupId}/problem-sets/{problemSetId}/problems", GROUP_ID, PROBLEM_SET_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"problemIds\":[\"" + problemId + "\"]}"))
        .andExpect(status().isOk());

    verify(problemSetService)
        .addProblems(
            GROUP_ID,
            PROBLEM_SET_ID,
            USER_ID,
            new ProblemSetAddProblemsRequest(List.of(problemId)));
  }

  @Test
  void addingProblemToProblemSetKeepsLegacyProblemsBody() throws Exception {
    ProblemRequest problem = legacyProblem();

    mockMvc
        .perform(
            post("/groups/{groupId}/problem-sets/{problemSetId}/problems", GROUP_ID, PROBLEM_SET_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"problems\":[" + legacyProblemJson() + "]}"))
        .andExpect(status().isOk());

    verify(problemSetService)
        .addProblems(
            GROUP_ID,
            PROBLEM_SET_ID,
            USER_ID,
            new ProblemSetAddProblemsRequest(List.of(problem), null));
  }

  @Test
  void problemSetProblemsPatchPassesBatchToService() throws Exception {
    UUID addProblemId = UUID.randomUUID();
    UUID removeProblemId = UUID.randomUUID();
    UUID currentProblemId = UUID.randomUUID();
    UUID replacementProblemId = UUID.randomUUID();

    mockMvc
        .perform(
            patch(
                    "/groups/{groupId}/problem-sets/{problemSetId}/problems",
                    GROUP_ID,
                    PROBLEM_SET_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"addProblemIds\":[\""
                        + addProblemId
                        + "\"],\"removeProblemIds\":[\""
                        + removeProblemId
                        + "\"],\"replacements\":[{\"problemId\":\""
                        + currentProblemId
                        + "\",\"replacementProblemId\":\""
                        + replacementProblemId
                        + "\"}]}"))
        .andExpect(status().isNoContent());

    verify(problemSetService)
        .patchProblems(
            GROUP_ID,
            PROBLEM_SET_ID,
            USER_ID,
            new ProblemSetProblemsPatchRequest(
                List.of(addProblemId),
                List.of(removeProblemId),
                List.of(
                    new ProblemSetProblemsPatchRequest.Replacement(
                        currentProblemId, replacementProblemId))));
  }

  @Test
  void problemSetProblemsPatchRejectsMissingOperations() throws Exception {
    mockMvc
        .perform(
            patch(
                    "/groups/{groupId}/problem-sets/{problemSetId}/problems",
                    GROUP_ID,
                    PROBLEM_SET_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(problemSetService);
  }

  @Test
  void problemSetProblemsPatchRejectsConflictingIds() throws Exception {
    UUID repeatedProblemId = UUID.randomUUID();

    mockMvc
        .perform(
            patch(
                    "/groups/{groupId}/problem-sets/{problemSetId}/problems",
                    GROUP_ID,
                    PROBLEM_SET_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"addProblemIds\":[\""
                        + repeatedProblemId
                        + "\"],\"removeProblemIds\":[\""
                        + repeatedProblemId
                        + "\"]}"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(problemSetService);
  }

  @Test
  void problemSetNamePatchPassesOnlyNameToService() throws Exception {
    mockMvc
        .perform(
            patch("/groups/{groupId}/problem-sets/{problemSetId}", GROUP_ID, PROBLEM_SET_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"수정된 문제집\"}"))
        .andExpect(status().isNoContent());

    verify(problemSetService)
        .updateProblemSetName(
            GROUP_ID, PROBLEM_SET_ID, USER_ID, new ProblemSetNamePatchRequest("수정된 문제집"));
  }

  @Test
  void practiceCreationPassesProblemIdsToService() throws Exception {
    UUID problemId = UUID.randomUUID();

    mockMvc
        .perform(
            post("/groups/{groupId}/practices", GROUP_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"title\":\"연습\",\"startDate\":\"2030-01-01T09:00:00+09:00\","
                        + "\"endDate\":\"2030-01-01T10:00:00+09:00\",\"problemIds\":[\""
                        + problemId
                        + "\"]}"))
        .andExpect(status().isCreated());

    verify(practiceService)
        .createPractice(
            GROUP_ID,
            USER_ID,
            new PracticeCreateRequest(
                "연습",
                LocalDateTime.parse("2030-01-01T00:00:00"),
                LocalDateTime.parse("2030-01-01T01:00:00"),
                List.of(problemId)));
  }

  @Test
  void practiceCreationKeepsLegacyProblemsBody() throws Exception {
    ProblemRequest problem = legacyProblem();

    mockMvc
        .perform(
            post("/groups/{groupId}/practices", GROUP_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"title\":\"연습\",\"startDate\":\"2030-01-01T09:00:00+09:00\","
                        + "\"endDate\":\"2030-01-01T10:00:00+09:00\",\"problems\":["
                        + legacyProblemJson()
                        + "]}"))
        .andExpect(status().isCreated());

    verify(practiceService)
        .createPractice(
            GROUP_ID,
            USER_ID,
            new PracticeCreateRequest(
                "연습",
                LocalDateTime.parse("2030-01-01T00:00:00"),
                LocalDateTime.parse("2030-01-01T01:00:00"),
                List.of(problem),
                null));
  }

  @Test
  void addingProblemToPracticePassesProblemIdsToService() throws Exception {
    UUID problemId = UUID.randomUUID();

    mockMvc
        .perform(
            post("/groups/{groupId}/practices/{practiceId}/problems", GROUP_ID, PRACTICE_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"problemIds\":[\"" + problemId + "\"]}"))
        .andExpect(status().isOk());

    verify(practiceService)
        .addProblems(
            GROUP_ID, PRACTICE_ID, USER_ID, new PracticeAddProblemsRequest(List.of(problemId)));
  }

  @Test
  void addingProblemToPracticeKeepsLegacyProblemsBody() throws Exception {
    ProblemRequest problem = legacyProblem();

    mockMvc
        .perform(
            post("/groups/{groupId}/practices/{practiceId}/problems", GROUP_ID, PRACTICE_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"problems\":[" + legacyProblemJson() + "]}"))
        .andExpect(status().isOk());

    verify(practiceService)
        .addProblems(
            GROUP_ID, PRACTICE_ID, USER_ID, new PracticeAddProblemsRequest(List.of(problem), null));
  }

  @Test
  void problemSetCreationRejectsTwoNonEmptyProblemInputs() throws Exception {
    assertMixedInputRejected(post("/groups/{groupId}/problem-sets", GROUP_ID), "\"name\":\"문제집\",");
  }

  @Test
  void addingProblemsToProblemSetRejectsTwoNonEmptyProblemInputs() throws Exception {
    assertMixedInputRejected(
        post("/groups/{groupId}/problem-sets/{problemSetId}/problems", GROUP_ID, PROBLEM_SET_ID),
        "");
  }

  @Test
  void practiceCreationRejectsTwoNonEmptyProblemInputs() throws Exception {
    assertMixedInputRejected(
        post("/groups/{groupId}/practices", GROUP_ID),
        "\"title\":\"연습\",\"startDate\":\"2030-01-01T09:00:00+09:00\","
            + "\"endDate\":\"2030-01-01T10:00:00+09:00\",");
  }

  @Test
  void addingProblemsToPracticeRejectsTwoNonEmptyProblemInputs() throws Exception {
    assertMixedInputRejected(
        post("/groups/{groupId}/practices/{practiceId}/problems", GROUP_ID, PRACTICE_ID), "");
  }

  @Test
  void emptyLegacyCompanionKeepsExistingUuidCompatibility() throws Exception {
    UUID problemId = UUID.randomUUID();

    mockMvc
        .perform(
            post("/groups/{groupId}/problem-sets", GROUP_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"name\":\"문제집\",\"problems\":[],\"problemIds\":[\"" + problemId + "\"]}"))
        .andExpect(status().isCreated());

    verify(problemSetService)
        .createProblemSet(
            GROUP_ID, USER_ID, new ProblemSetCreateRequest("문제집", List.of(), List.of(problemId)));
  }

  @Test
  void openApiDocumentsCompatibilityInputsAndMissingProblemResponses() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.components.schemas.ProblemSetCreateRequest.properties.problems.deprecated")
                .value(true))
        .andExpect(
            jsonPath("$.components.schemas.ProblemSetCreateRequest.properties.problemIds").exists())
        .andExpect(
            jsonPath("$.paths['/groups/{groupId}/problem-sets'].post.responses['404']").exists())
        .andExpect(
            jsonPath("$.paths['/groups/{groupId}/practices'].post.responses['404']").exists());
  }

  @Test
  void omittedProblemInputsRemainInvalid() throws Exception {
    mockMvc
        .perform(
            post("/groups/{groupId}/problem-sets", GROUP_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"문제집\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"));

    verifyNoInteractions(problemSetService);
  }

  @Test
  void malformedProblemIdRemainsMalformedRequest() throws Exception {
    mockMvc
        .perform(
            post("/groups/{groupId}/problem-sets", GROUP_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"문제집\",\"problemIds\":[\"not-a-uuid\"]}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));

    verifyNoInteractions(problemSetService);
  }

  private void assertMixedInputRejected(
      org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
      String prefix)
      throws Exception {
    UUID problemId = UUID.randomUUID();
    mockMvc
        .perform(
            request
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{"
                        + prefix
                        + "\"problems\":["
                        + legacyProblemJson()
                        + "],\"problemIds\":[\""
                        + problemId
                        + "\"]}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"));

    verifyNoInteractions(problemSetService, practiceService);
  }

  private Cookie accessCookie() {
    return new Cookie("access_token", jwtProvider.createAccessToken(USER_ID.toString()));
  }

  private ProblemRequest legacyProblem() {
    return new ProblemRequest(
        ProblemProvider.BOJ, "1000", "A+B", "https://www.acmicpc.net/problem/1000", "BRONZE_5");
  }

  private String legacyProblemJson() {
    return "{\"provider\":\"BOJ\",\"externalProblemId\":\"1000\","
        + "\"name\":\"A+B\",\"url\":\"https://www.acmicpc.net/problem/1000\","
        + "\"difficulty\":\"BRONZE_5\"}";
  }
}
