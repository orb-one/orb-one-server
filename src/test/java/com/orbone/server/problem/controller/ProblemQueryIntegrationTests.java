package com.orbone.server.problem.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemListResponse;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problem.service.ProblemMockCatalogService;
import com.orbone.server.problem.service.ProblemNotFoundException;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProblemQueryIntegrationTests {

  private static final UUID PROBLEM_ID = UUID.fromString("20000000-0000-0000-0000-000000000001");
  private static final UUID REQUESTER_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private ProblemMockCatalogService problemQueryService;

  @Test
  void getProblemsReturnsRequestedPage() throws Exception {
    when(problemQueryService.getProblems(null, null, null, 1, 10))
        .thenReturn(
            new ProblemListResponse(
                List.of(
                    new ProblemResponse(
                        PROBLEM_ID,
                        ProblemProvider.BOJ,
                        "1000",
                        "A+B",
                        "https://www.acmicpc.net/problem/1000",
                        "BRONZE_5")),
                1,
                10,
                11,
                2));

    mockMvc
        .perform(getRequest("/problems").param("page", "1").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.problems[0].problemId").value(PROBLEM_ID.toString()))
        .andExpect(jsonPath("$.problems[0].difficulty").value("BRONZE_5"))
        .andExpect(jsonPath("$.page").value(1))
        .andExpect(jsonPath("$.size").value(10))
        .andExpect(jsonPath("$.totalElements").value(11))
        .andExpect(jsonPath("$.totalPages").value(2));

    verify(problemQueryService).getProblems(null, null, null, 1, 10);
  }

  @Test
  void getProblemsPassesSearchFiltersToService() throws Exception {
    when(problemQueryService.getProblems("1000", ProblemProvider.BOJ, "BRONZE_5", 0, 20))
        .thenReturn(new ProblemListResponse(List.of(), 0, 20, 0, 0));

    mockMvc
        .perform(
            getRequest("/problems")
                .param("keyword", "1000")
                .param("provider", "BOJ")
                .param("difficulty", "BRONZE_5"))
        .andExpect(status().isOk());

    verify(problemQueryService).getProblems("1000", ProblemProvider.BOJ, "BRONZE_5", 0, 20);
  }

  @Test
  void getProblemReturnsDetail() throws Exception {
    when(problemQueryService.getProblem(PROBLEM_ID))
        .thenReturn(
            new ProblemResponse(
                PROBLEM_ID,
                ProblemProvider.SWEA,
                "1204",
                "최빈수 구하기",
                "https://example.com/1204",
                null));

    mockMvc
        .perform(getRequest("/problems/{problemId}", PROBLEM_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.provider").value("SWEA"))
        .andExpect(jsonPath("$.difficulty").isEmpty());

    verify(problemQueryService).getProblem(PROBLEM_ID);
  }

  @Test
  void getProblemReturnsProblemNotFoundCode() throws Exception {
    doThrow(new ProblemNotFoundException("문제를 찾을 수 없습니다."))
        .when(problemQueryService)
        .getProblem(PROBLEM_ID);

    mockMvc
        .perform(getRequest("/problems/{problemId}", PROBLEM_ID))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("PROBLEM_NOT_FOUND"));
  }

  @Test
  void getProblemsWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(get("/problems"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  @Test
  void getProblemsRejectsNegativePage() throws Exception {
    mockMvc
        .perform(getRequest("/problems").param("page", "-1"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"));
  }

  private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder getRequest(
      String urlTemplate, Object... uriVariables) {
    return get(urlTemplate, uriVariables)
        .cookie(new Cookie("access_token", jwtProvider.createAccessToken(REQUESTER_ID.toString())));
  }
}
