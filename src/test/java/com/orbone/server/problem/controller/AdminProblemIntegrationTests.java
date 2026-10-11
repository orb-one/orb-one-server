package com.orbone.server.problem.controller;

import static com.orbone.server.support.fixture.UserAccountFixture.admin;
import static com.orbone.server.support.fixture.UserAccountFixture.user;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.AdminProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problem.service.ProblemAdminService;
import java.util.Optional;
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
class AdminProblemIntegrationTests {

  private static final String ADMIN_ID = "30000000-0000-0000-0000-000000000001";
  private static final String USER_ID = "30000000-0000-0000-0000-000000000002";
  private static final UUID PROBLEM_ID = UUID.fromString("30000000-0000-0000-0000-000000000003");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private UserAccountRepository userAccountRepository;
  @MockitoBean private ProblemAdminService problemAdminService;

  @Test
  void adminCanCreateProblem() throws Exception {
    when(userAccountRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin(ADMIN_ID)));
    when(problemAdminService.createProblem(any()))
        .thenReturn(
            new ProblemResponse(
                PROBLEM_ID,
                ProblemProvider.BOJ,
                "1000",
                "A+B",
                "https://www.acmicpc.net/problem/1000",
                "BRONZE_5"));

    mockMvc
        .perform(
            post("/admin/problems")
                .cookie(accessCookie(ADMIN_ID))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"provider":"BOJ","externalProblemId":"1000","name":"A+B",
                     "url":"https://www.acmicpc.net/problem/1000","difficulty":"BRONZE_5"}
                    """))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "/problems/" + PROBLEM_ID))
        .andExpect(jsonPath("$.difficulty").value("BRONZE_5"));

    verify(problemAdminService)
        .createProblem(
            new AdminProblemRequest(
                ProblemProvider.BOJ,
                "1000",
                "A+B",
                "https://www.acmicpc.net/problem/1000",
                "BRONZE_5"));
  }

  @Test
  void adminCanCreateLeetCodeProblemWithOriginalValues() throws Exception {
    when(userAccountRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin(ADMIN_ID)));
    when(problemAdminService.createProblem(any()))
        .thenReturn(
            new ProblemResponse(
                PROBLEM_ID,
                ProblemProvider.LEETCODE,
                "1",
                "Two Sum",
                "https://leetcode.com/problems/two-sum/",
                "EASY"));

    mockMvc
        .perform(
            post("/admin/problems")
                .cookie(accessCookie(ADMIN_ID))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"provider":"LEETCODE","externalProblemId":"1","name":"Two Sum",
                     "url":"https://leetcode.com/problems/two-sum/","difficulty":"EASY"}
                    """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.provider").value("LEETCODE"))
        .andExpect(jsonPath("$.externalProblemId").value("1"))
        .andExpect(jsonPath("$.url").value("https://leetcode.com/problems/two-sum/"))
        .andExpect(jsonPath("$.difficulty").value("EASY"));

    verify(problemAdminService)
        .createProblem(
            new AdminProblemRequest(
                ProblemProvider.LEETCODE,
                "1",
                "Two Sum",
                "https://leetcode.com/problems/two-sum/",
                "EASY"));
  }

  @Test
  void unsupportedResponseTypeIsRejectedBeforeProblemCreation() throws Exception {
    when(userAccountRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin(ADMIN_ID)));

    mockMvc
        .perform(
            post("/admin/problems")
                .cookie(accessCookie(ADMIN_ID))
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_XML)
                .content(
                    """
                    {"provider":"BOJ","externalProblemId":"1000","name":"A+B",
                     "url":"https://www.acmicpc.net/problem/1000","difficulty":"BRONZE_5"}
                    """))
        .andExpect(status().isNotAcceptable());

    verify(problemAdminService, never()).createProblem(any());
  }

  @Test
  void normalUserCannotUpdateProblem() throws Exception {
    when(userAccountRepository.findById(USER_ID)).thenReturn(Optional.of(user(USER_ID)));

    mockMvc
        .perform(
            put("/admin/problems/{problemId}", PROBLEM_ID)
                .cookie(accessCookie(USER_ID))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"provider":"BOJ","externalProblemId":"1000","name":"A+B",
                     "url":"https://www.acmicpc.net/problem/1000","difficulty":"BRONZE_5"}
                    """))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));

    verify(problemAdminService, never()).updateProblem(any(), any());
  }

  @Test
  void unauthenticatedUserCannotDeleteProblem() throws Exception {
    mockMvc
        .perform(delete("/admin/problems/{problemId}", PROBLEM_ID))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));

    verify(problemAdminService, never()).deleteProblem(any());
  }

  private jakarta.servlet.http.Cookie accessCookie(String userId) {
    return new jakarta.servlet.http.Cookie("access_token", jwtProvider.createAccessToken(userId));
  }
}
