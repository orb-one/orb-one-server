package com.orbone.server.common.error;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.group.service.GroupNotEmptyException;
import com.orbone.server.group.service.GroupService;
import com.orbone.server.practice.dto.PracticeUpdateRequest;
import com.orbone.server.practice.service.PracticeForbiddenException;
import com.orbone.server.practice.service.PracticeService;
import com.orbone.server.problemset.dto.ProblemSetUpdateRequest;
import com.orbone.server.problemset.service.ProblemSetForbiddenException;
import com.orbone.server.problemset.service.ProblemSetService;
import jakarta.servlet.http.Cookie;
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
class ExceptionHandlerPriorityIntegrationTests {

  private static final UUID USER_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("10000000-0000-0000-0000-000000000002");
  private static final UUID PROBLEM_SET_ID =
      UUID.fromString("10000000-0000-0000-0000-000000000003");
  private static final UUID PRACTICE_ID = UUID.fromString("10000000-0000-0000-0000-000000000004");

  @Autowired private MockMvc mockMvc;

  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private ProblemSetService problemSetService;

  @MockitoBean private PracticeService practiceService;

  @MockitoBean private GroupService groupService;

  @Test
  void problemSetForbiddenExceptionReturnsDomainForbiddenResponse() throws Exception {
    when(problemSetService.updateProblemSet(
            eq(GROUP_ID), eq(PROBLEM_SET_ID), eq(USER_ID), any(ProblemSetUpdateRequest.class)))
        .thenThrow(new ProblemSetForbiddenException("forbidden"));

    mockMvc
        .perform(
            put("/groups/{groupId}/problem-sets/{problemSetId}", GROUP_ID, PROBLEM_SET_ID)
                .with(csrf())
                .cookie(accessTokenCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "name": "updated problem set",
                      "problems": [
                        {
                          "provider": "BOJ",
                          "externalProblemId": "1000",
                          "name": "A+B",
                          "url": "https://www.acmicpc.net/problem/1000"
                        }
                      ]
                    }
                    """))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("PROBLEM_SET_FORBIDDEN"));
  }

  @Test
  void practiceForbiddenExceptionReturnsDomainForbiddenResponse() throws Exception {
    when(practiceService.updatePractice(
            eq(GROUP_ID), eq(PRACTICE_ID), eq(USER_ID), any(PracticeUpdateRequest.class)))
        .thenThrow(new PracticeForbiddenException("forbidden"));

    mockMvc
        .perform(
            put("/groups/{groupId}/practices/{practiceId}", GROUP_ID, PRACTICE_ID)
                .with(csrf())
                .cookie(accessTokenCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "title": "updated practice",
                      "startDate": "2026-08-01T09:00:00",
                      "endDate": "2026-08-02T09:00:00"
                    }
                    """))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("PRACTICE_FORBIDDEN"));
  }

  @Test
  void groupNotEmptyExceptionReturnsDomainConflictResponse() throws Exception {
    doThrow(new GroupNotEmptyException()).when(groupService).closeGroup(GROUP_ID, USER_ID);

    mockMvc
        .perform(delete("/groups/{groupId}", GROUP_ID).with(csrf()).cookie(accessTokenCookie()))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("GROUP_NOT_EMPTY"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  private Cookie accessTokenCookie() {
    return new Cookie("access_token", jwtProvider.createAccessToken(USER_ID.toString()));
  }
}
