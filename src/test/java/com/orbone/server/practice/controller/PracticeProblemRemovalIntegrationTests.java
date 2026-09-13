package com.orbone.server.practice.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.practice.service.PracticeMinimumProblemRequiredException;
import com.orbone.server.practice.service.PracticeService;
import com.orbone.server.practice.service.ProblemNotInPracticeException;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class PracticeProblemRemovalIntegrationTests {

  private static final UUID REQUESTER_ID = UUID.fromString("21000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("21000000-0000-0000-0000-000000000002");
  private static final UUID PRACTICE_ID = UUID.fromString("21000000-0000-0000-0000-000000000003");
  private static final UUID PROBLEM_ID = UUID.fromString("21000000-0000-0000-0000-000000000004");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private PracticeService practiceService;

  @Test
  void removeProblemReturnsNoContent() throws Exception {
    mockMvc.perform(deleteRequest()).andExpect(status().isNoContent());

    verify(practiceService).removeProblem(GROUP_ID, PRACTICE_ID, PROBLEM_ID, REQUESTER_ID);
  }

  @Test
  void removeProblemReturnsNotFoundForProblemOutsidePractice() throws Exception {
    doThrow(new ProblemNotInPracticeException("문제를 찾을 수 없습니다."))
        .when(practiceService)
        .removeProblem(GROUP_ID, PRACTICE_ID, PROBLEM_ID, REQUESTER_ID);

    mockMvc
        .perform(deleteRequest())
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("PROBLEM_NOT_IN_PRACTICE"));
  }

  @Test
  void removeProblemReturnsConflictForLastProblem() throws Exception {
    doThrow(new PracticeMinimumProblemRequiredException("최소 문제가 필요합니다."))
        .when(practiceService)
        .removeProblem(GROUP_ID, PRACTICE_ID, PROBLEM_ID, REQUESTER_ID);

    mockMvc
        .perform(deleteRequest())
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("PRACTICE_MINIMUM_PROBLEM_REQUIRED"));
  }

  @Test
  void removeProblemWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(
            delete(
                "/groups/{groupId}/practices/{practiceId}/problems/{problemId}",
                GROUP_ID,
                PRACTICE_ID,
                PROBLEM_ID))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  private MockHttpServletRequestBuilder deleteRequest() {
    return delete(
            "/groups/{groupId}/practices/{practiceId}/problems/{problemId}",
            GROUP_ID,
            PRACTICE_ID,
            PROBLEM_ID)
        .cookie(new Cookie("access_token", jwtProvider.createAccessToken(REQUESTER_ID.toString())));
  }
}
