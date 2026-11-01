package com.orbone.server.practice.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.practice.dto.PracticeDetailResponse;
import com.orbone.server.practice.dto.PracticeSummaryResponse;
import com.orbone.server.practice.service.PracticeForbiddenException;
import com.orbone.server.practice.service.PracticeNotFoundException;
import com.orbone.server.practice.service.PracticeService;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.List;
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
class PracticeQueryIntegrationTests {

  private static final UUID REQUESTER_ID = UUID.fromString("30000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("30000000-0000-0000-0000-000000000002");
  private static final UUID PRACTICE_ID = UUID.fromString("30000000-0000-0000-0000-000000000003");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private PracticeService practiceService;

  @Test
  void getPracticesReturnsStartDateDescendingList() throws Exception {
    when(practiceService.getPractices(GROUP_ID, REQUESTER_ID))
        .thenReturn(
            List.of(
                new PracticeSummaryResponse(
                    PRACTICE_ID,
                    GROUP_ID,
                    "최근 연습",
                    Instant.parse("2026-08-02T00:00:00Z"),
                    Instant.parse("2026-08-09T00:00:00Z"),
                    REQUESTER_ID,
                    Instant.parse("2026-08-01T00:00:00Z"),
                    Instant.parse("2026-08-01T00:00:00Z"))));

    mockMvc
        .perform(getRequest())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].practiceId").value(PRACTICE_ID.toString()))
        .andExpect(jsonPath("$[0].title").value("최근 연습"))
        .andExpect(jsonPath("$[0].startDate").value("2026-08-02T00:00:00Z"))
        .andExpect(jsonPath("$[0].endDate").value("2026-08-09T00:00:00Z"));

    verify(practiceService).getPractices(GROUP_ID, REQUESTER_ID);
  }

  @Test
  void getPracticeReturnsDetailWithProblems() throws Exception {
    when(practiceService.getPractice(GROUP_ID, PRACTICE_ID, REQUESTER_ID))
        .thenReturn(
            new PracticeDetailResponse(
                PRACTICE_ID,
                GROUP_ID,
                "연습",
                Instant.parse("2026-08-01T00:00:00Z"),
                Instant.parse("2026-08-08T00:00:00Z"),
                List.of(),
                REQUESTER_ID,
                Instant.parse("2026-08-01T00:00:00Z"),
                Instant.parse("2026-08-01T00:00:00Z")));

    mockMvc
        .perform(getRequest(PRACTICE_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.practiceId").value(PRACTICE_ID.toString()))
        .andExpect(jsonPath("$.problems").isArray())
        .andExpect(jsonPath("$.startDate").value("2026-08-01T00:00:00Z"))
        .andExpect(jsonPath("$.endDate").value("2026-08-08T00:00:00Z"));

    verify(practiceService).getPractice(GROUP_ID, PRACTICE_ID, REQUESTER_ID);
  }

  @Test
  void getPracticesRejectsNonMember() throws Exception {
    doThrow(new PracticeForbiddenException("현재 그룹 멤버만 연습을 조회할 수 있습니다."))
        .when(practiceService)
        .getPractices(GROUP_ID, REQUESTER_ID);

    mockMvc
        .perform(getRequest())
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("PRACTICE_FORBIDDEN"));
  }

  @Test
  void getPracticeReturnsNotFoundCode() throws Exception {
    doThrow(new PracticeNotFoundException("연습을 찾을 수 없습니다."))
        .when(practiceService)
        .getPractice(GROUP_ID, PRACTICE_ID, REQUESTER_ID);

    mockMvc
        .perform(getRequest(PRACTICE_ID))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("PRACTICE_NOT_FOUND"));
  }

  @Test
  void getPracticesWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(get("/groups/{groupId}/practices", GROUP_ID))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  private MockHttpServletRequestBuilder getRequest() {
    return get("/groups/{groupId}/practices", GROUP_ID)
        .cookie(new Cookie("access_token", jwtProvider.createAccessToken(REQUESTER_ID.toString())));
  }

  private MockHttpServletRequestBuilder getRequest(UUID practiceId) {
    return get("/groups/{groupId}/practices/{practiceId}", GROUP_ID, practiceId)
        .cookie(new Cookie("access_token", jwtProvider.createAccessToken(REQUESTER_ID.toString())));
  }
}
