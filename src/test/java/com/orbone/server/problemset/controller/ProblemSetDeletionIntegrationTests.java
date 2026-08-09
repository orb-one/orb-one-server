package com.orbone.server.problemset.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.problemset.service.ProblemSetForbiddenException;
import com.orbone.server.problemset.service.ProblemSetNotFoundException;
import com.orbone.server.problemset.service.ProblemSetService;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProblemSetDeletionIntegrationTests {

  private static final UUID REQUESTER_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("10000000-0000-0000-0000-000000000002");
  private static final UUID PROBLEM_SET_ID =
      UUID.fromString("10000000-0000-0000-0000-000000000003");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private ProblemSetService problemSetService;

  @Test
  void deleteProblemSetReturnsNoContent() throws Exception {
    mockMvc.perform(deleteRequest()).andExpect(status().isNoContent());

    verify(problemSetService).deleteProblemSet(GROUP_ID, PROBLEM_SET_ID, REQUESTER_ID);
  }

  @Test
  void deleteProblemSetReturnsForbiddenCode() throws Exception {
    doThrow(new ProblemSetForbiddenException("삭제 권한이 없습니다."))
        .when(problemSetService)
        .deleteProblemSet(GROUP_ID, PROBLEM_SET_ID, REQUESTER_ID);

    mockMvc
        .perform(deleteRequest())
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("PROBLEM_SET_FORBIDDEN"));
  }

  @Test
  void deleteProblemSetReturnsNotFoundCode() throws Exception {
    doThrow(new ProblemSetNotFoundException("문제집을 찾을 수 없습니다."))
        .when(problemSetService)
        .deleteProblemSet(GROUP_ID, PROBLEM_SET_ID, REQUESTER_ID);

    mockMvc
        .perform(deleteRequest())
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("PROBLEM_SET_NOT_FOUND"));
  }

  @Test
  void deleteProblemSetWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(
            delete("/groups/{groupId}/problem-sets/{problemSetId}", GROUP_ID, PROBLEM_SET_ID)
                .with(csrf()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
      deleteRequest() {
    return delete("/groups/{groupId}/problem-sets/{problemSetId}", GROUP_ID, PROBLEM_SET_ID)
        .with(csrf())
        .cookie(new Cookie("access_token", jwtProvider.createAccessToken(REQUESTER_ID.toString())));
  }
}
