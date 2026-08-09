package com.orbone.server.solution.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.service.ProblemNotFoundException;
import com.orbone.server.solution.dto.SolutionCreateRequest;
import com.orbone.server.solution.dto.SolutionCreateResponse;
import com.orbone.server.solution.dto.SolutionDetailResponse;
import com.orbone.server.solution.dto.SolutionListResponse;
import com.orbone.server.solution.dto.SolutionSummaryResponse;
import com.orbone.server.solution.service.SolutionNotFoundException;
import com.orbone.server.solution.service.SolutionService;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class SolutionExistingApiIntegrationTests {

  private static final String AUTHOR_ID = "30000000-0000-0000-0000-000000000001";
  private static final String OTHER_USER_ID = "30000000-0000-0000-0000-000000000002";
  private static final UUID PROBLEM_ID = UUID.fromString("30000000-0000-0000-0000-000000000003");
  private static final UUID SOLUTION_ID = UUID.fromString("30000000-0000-0000-0000-000000000004");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;
  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private SolutionService solutionService;

  @Test
  void createSolutionReturnsCreatedIdForAuthenticatedAuthor() throws Exception {
    SolutionCreateRequest request = createRequest();
    when(solutionService.createSolution(AUTHOR_ID, request))
        .thenReturn(new SolutionCreateResponse(SOLUTION_ID));

    mockMvc
        .perform(postRequest().content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.solutionId").value(SOLUTION_ID.toString()));

    verify(solutionService).createSolution(AUTHOR_ID, request);
  }

  @Test
  void createSolutionReturnsProblemNotFound() throws Exception {
    SolutionCreateRequest request = createRequest();
    doThrow(new ProblemNotFoundException("문제를 찾을 수 없습니다."))
        .when(solutionService)
        .createSolution(AUTHOR_ID, request);

    mockMvc
        .perform(postRequest().content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("PROBLEM_NOT_FOUND"));
  }

  @Test
  void createSolutionRejectsMissingRequiredFields() throws Exception {
    mockMvc
        .perform(
            postRequest("30000000-0000-0000-0000-000000000010")
                .content("{\"problemId\":\"" + PROBLEM_ID + "\",\"code\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"));
  }

  @Test
  void createSolutionRejectsCodeLargerThan32KiBInUtf8() throws Exception {
    String oversizedCode = "가".repeat(10_923);

    mockMvc
        .perform(
            postRequest("30000000-0000-0000-0000-000000000011")
                .content(
                    objectMapper.writeValueAsString(
                        new SolutionCreateRequest(
                            PROBLEM_ID, "Java", oversizedCode, true, false, null, null, null))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"));
  }

  @Test
  void createSolutionWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(
            post("/solutions")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest())))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  @Test
  void getSolutionsReturnsFilteredList() throws Exception {
    when(solutionService.getSolutions(AUTHOR_ID, OTHER_USER_ID, PROBLEM_ID, 0, 20))
        .thenReturn(
            new SolutionListResponse(
                List.of(
                    new SolutionSummaryResponse(
                        SOLUTION_ID,
                        PROBLEM_ID,
                        OTHER_USER_ID,
                        "algo_master",
                        "A+B",
                        ProblemProvider.BOJ,
                        "1000",
                        "BRONZE_5",
                        "Java",
                        true,
                        false,
                        LocalDateTime.of(2026, 8, 6, 0, 0))),
                0,
                20,
                1,
                1));

    mockMvc
        .perform(
            getRequest("/solutions")
                .param("userId", OTHER_USER_ID)
                .param("problemId", PROBLEM_ID.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.solutions[0].solutionId").value(SOLUTION_ID.toString()))
        .andExpect(jsonPath("$.solutions[0].userId").value(OTHER_USER_ID))
        .andExpect(jsonPath("$.solutions[0].authorNickname").value("algo_master"))
        .andExpect(jsonPath("$.solutions[0].problemName").value("A+B"))
        .andExpect(jsonPath("$.solutions[0].problemProvider").value("BOJ"))
        .andExpect(jsonPath("$.solutions[0].problemNumber").value("1000"))
        .andExpect(jsonPath("$.solutions[0].problemDifficulty").value("BRONZE_5"))
        .andExpect(jsonPath("$.page").value(0))
        .andExpect(jsonPath("$.size").value(20));

    verify(solutionService).getSolutions(AUTHOR_ID, OTHER_USER_ID, PROBLEM_ID, 0, 20);
  }

  @Test
  void getSolutionsFiltersByProblemIdWhenUserIdIsAbsent() throws Exception {
    when(solutionService.getSolutions(AUTHOR_ID, null, PROBLEM_ID, 0, 20))
        .thenReturn(
            new SolutionListResponse(
                List.of(
                    new SolutionSummaryResponse(
                        SOLUTION_ID,
                        PROBLEM_ID,
                        OTHER_USER_ID,
                        "algo_master",
                        "A+B",
                        ProblemProvider.BOJ,
                        "1000",
                        "BRONZE_5",
                        "Java",
                        true,
                        false,
                        LocalDateTime.of(2026, 8, 6, 0, 0))),
                0,
                20,
                1,
                1));

    mockMvc
        .perform(getRequest("/solutions").param("problemId", PROBLEM_ID.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.solutions[0].problemId").value(PROBLEM_ID.toString()));

    verify(solutionService).getSolutions(AUTHOR_ID, null, PROBLEM_ID, 0, 20);
  }

  @Test
  void getSolutionsRejectsMalformedProblemId() throws Exception {
    mockMvc
        .perform(getRequest("/solutions").param("problemId", "not-a-uuid"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PATH_VARIABLE"));
  }

  @Test
  void getSolutionsRejectsOutOfRangePageSize() throws Exception {
    mockMvc
        .perform(getRequest("/solutions").param("size", "101"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"));
  }

  @Test
  void getSolutionsWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(get("/solutions"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  @Test
  void getSolutionDetailReturnsPublicDetail() throws Exception {
    when(solutionService.getSolutionDetail(AUTHOR_ID, SOLUTION_ID)).thenReturn(detailResponse());

    mockMvc
        .perform(getRequest("/solutions/{solutionId}", SOLUTION_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.solutionId").value(SOLUTION_ID.toString()))
        .andExpect(jsonPath("$.authorNickname").value("algo_master"))
        .andExpect(jsonPath("$.code").value("class Main {}"));

    verify(solutionService).getSolutionDetail(AUTHOR_ID, SOLUTION_ID);
  }

  @Test
  void getSolutionDetailReturnsNotFoundForHiddenOrMissingSolution() throws Exception {
    doThrow(new SolutionNotFoundException("풀이를 찾을 수 없습니다."))
        .when(solutionService)
        .getSolutionDetail(AUTHOR_ID, SOLUTION_ID);

    mockMvc
        .perform(getRequest("/solutions/{solutionId}", SOLUTION_ID))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("SOLUTION_NOT_FOUND"));
  }

  @Test
  void getSolutionDetailRejectsMalformedSolutionId() throws Exception {
    mockMvc
        .perform(getRequest("/solutions/{solutionId}", "not-a-uuid"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PATH_VARIABLE"));
  }

  @Test
  void getSolutionDetailWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(get("/solutions/{solutionId}", SOLUTION_ID))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  private SolutionCreateRequest createRequest() {
    return new SolutionCreateRequest(
        PROBLEM_ID, "Java", "class Main {}", true, false, 512, 10, "풀이 설명");
  }

  private SolutionDetailResponse detailResponse() {
    return new SolutionDetailResponse(
        SOLUTION_ID,
        PROBLEM_ID,
        AUTHOR_ID,
        "algo_master",
        "Java",
        "class Main {}",
        "풀이 설명",
        true,
        false,
        512,
        10,
        LocalDateTime.of(2026, 8, 1, 0, 0),
        LocalDateTime.of(2026, 8, 6, 0, 0));
  }

  private MockHttpServletRequestBuilder postRequest() {
    return postRequest(AUTHOR_ID);
  }

  private MockHttpServletRequestBuilder postRequest(String userId) {
    return post("/solutions")
        .with(csrf())
        .cookie(accessTokenCookie(userId))
        .contentType(MediaType.APPLICATION_JSON);
  }

  private MockHttpServletRequestBuilder getRequest(String urlTemplate, Object... uriVariables) {
    return get(urlTemplate, uriVariables).cookie(accessTokenCookie(AUTHOR_ID));
  }

  private Cookie accessTokenCookie(String userId) {
    return new Cookie("access_token", jwtProvider.createAccessToken(userId));
  }
}
