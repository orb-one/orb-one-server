package com.orbone.server.problemset.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problemset.dto.ProblemSetReplaceProblemRequest;
import com.orbone.server.problemset.dto.ProblemSetReplaceProblemResponse;
import com.orbone.server.problemset.service.ProblemAlreadyInSetException;
import com.orbone.server.problemset.service.ProblemNotInSetException;
import com.orbone.server.problemset.service.ProblemSetService;
import jakarta.servlet.http.Cookie;
import java.time.LocalDateTime;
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
class ProblemSetProblemMutationIntegrationTests {

  private static final UUID REQUESTER_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("10000000-0000-0000-0000-000000000002");
  private static final UUID PROBLEM_SET_ID =
      UUID.fromString("10000000-0000-0000-0000-000000000003");
  private static final UUID CURRENT_PROBLEM_ID =
      UUID.fromString("10000000-0000-0000-0000-000000000004");
  private static final UUID REPLACEMENT_PROBLEM_ID =
      UUID.fromString("10000000-0000-0000-0000-000000000005");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private ProblemSetService problemSetService;

  @Test
  void replaceProblemReturnsTheReplacement() throws Exception {
    ProblemResponse replacement =
        new ProblemResponse(
            REPLACEMENT_PROBLEM_ID,
            ProblemProvider.BOJ,
            "1001",
            "A-B",
            "https://www.acmicpc.net/problem/1001");
    when(problemSetService.replaceProblem(
            eq(GROUP_ID),
            eq(PROBLEM_SET_ID),
            eq(CURRENT_PROBLEM_ID),
            eq(REQUESTER_ID),
            eq(new ProblemSetReplaceProblemRequest(REPLACEMENT_PROBLEM_ID))))
        .thenReturn(
            new ProblemSetReplaceProblemResponse(
                PROBLEM_SET_ID,
                GROUP_ID,
                CURRENT_PROBLEM_ID,
                replacement,
                LocalDateTime.of(2026, 8, 21, 10, 30)));

    mockMvc
        .perform(
            patch(
                    "/groups/{groupId}/problem-sets/{problemSetId}/problems/{problemId}",
                    GROUP_ID,
                    PROBLEM_SET_ID,
                    CURRENT_PROBLEM_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"replacementProblemId\":\"" + REPLACEMENT_PROBLEM_ID + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.previousProblemId").value(CURRENT_PROBLEM_ID.toString()))
        .andExpect(jsonPath("$.problem.problemId").value(REPLACEMENT_PROBLEM_ID.toString()));
  }

  @Test
  void replaceProblemRejectsAnEmptyReplacementId() throws Exception {
    mockMvc
        .perform(
            patch(
                    "/groups/{groupId}/problem-sets/{problemSetId}/problems/{problemId}",
                    GROUP_ID,
                    PROBLEM_SET_ID,
                    CURRENT_PROBLEM_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"));
  }

  @Test
  void replaceProblemReturnsConflictWhenReplacementAlreadyExists() throws Exception {
    when(problemSetService.replaceProblem(
            eq(GROUP_ID),
            eq(PROBLEM_SET_ID),
            eq(CURRENT_PROBLEM_ID),
            eq(REQUESTER_ID),
            eq(new ProblemSetReplaceProblemRequest(REPLACEMENT_PROBLEM_ID))))
        .thenThrow(new ProblemAlreadyInSetException("이미 포함된 문제입니다."));

    mockMvc
        .perform(
            patch(
                    "/groups/{groupId}/problem-sets/{problemSetId}/problems/{problemId}",
                    GROUP_ID,
                    PROBLEM_SET_ID,
                    CURRENT_PROBLEM_ID)
                .cookie(accessCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"replacementProblemId\":\"" + REPLACEMENT_PROBLEM_ID + "\"}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("PROBLEM_ALREADY_IN_SET"));
  }

  @Test
  void removeProblemReturnsNoContent() throws Exception {
    mockMvc
        .perform(
            delete(
                    "/groups/{groupId}/problem-sets/{problemSetId}/problems/{problemId}",
                    GROUP_ID,
                    PROBLEM_SET_ID,
                    CURRENT_PROBLEM_ID)
                .cookie(accessCookie()))
        .andExpect(status().isNoContent());

    verify(problemSetService)
        .removeProblem(GROUP_ID, PROBLEM_SET_ID, CURRENT_PROBLEM_ID, REQUESTER_ID);
  }

  @Test
  void removeProblemReturnsNotFoundWhenConnectionDoesNotExist() throws Exception {
    doThrow(new ProblemNotInSetException("문제가 포함되어 있지 않습니다."))
        .when(problemSetService)
        .removeProblem(GROUP_ID, PROBLEM_SET_ID, CURRENT_PROBLEM_ID, REQUESTER_ID);

    mockMvc
        .perform(
            delete(
                    "/groups/{groupId}/problem-sets/{problemSetId}/problems/{problemId}",
                    GROUP_ID,
                    PROBLEM_SET_ID,
                    CURRENT_PROBLEM_ID)
                .cookie(accessCookie()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("PROBLEM_NOT_IN_SET"));
  }

  @Test
  void problemMutationWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(
            delete(
                "/groups/{groupId}/problem-sets/{problemSetId}/problems/{problemId}",
                GROUP_ID,
                PROBLEM_SET_ID,
                CURRENT_PROBLEM_ID))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  private Cookie accessCookie() {
    return new Cookie("access_token", jwtProvider.createAccessToken(REQUESTER_ID.toString()));
  }
}
