package com.orbone.server.practice.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.practice.service.PracticeForbiddenException;
import com.orbone.server.practice.service.PracticeNotFoundException;
import com.orbone.server.practice.service.PracticeService;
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
class PracticeDeletionIntegrationTests {

  private static final UUID REQUESTER_ID = UUID.fromString("20000000-0000-0000-0000-000000000001");
  private static final UUID GROUP_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");
  private static final UUID PRACTICE_ID = UUID.fromString("20000000-0000-0000-0000-000000000003");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;

  @MockitoBean private PracticeService practiceService;

  @Test
  void deletePracticeReturnsNoContent() throws Exception {
    mockMvc.perform(deleteRequest()).andExpect(status().isNoContent());

    verify(practiceService).deletePractice(GROUP_ID, PRACTICE_ID, REQUESTER_ID);
  }

  @Test
  void deletePracticeReturnsForbiddenCode() throws Exception {
    doThrow(new PracticeForbiddenException("삭제 권한이 없습니다."))
        .when(practiceService)
        .deletePractice(GROUP_ID, PRACTICE_ID, REQUESTER_ID);

    mockMvc
        .perform(deleteRequest())
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("PRACTICE_FORBIDDEN"));
  }

  @Test
  void deletePracticeReturnsNotFoundCode() throws Exception {
    doThrow(new PracticeNotFoundException("연습을 찾을 수 없습니다."))
        .when(practiceService)
        .deletePractice(GROUP_ID, PRACTICE_ID, REQUESTER_ID);

    mockMvc
        .perform(deleteRequest())
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("PRACTICE_NOT_FOUND"));
  }

  @Test
  void deletePracticeWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(
            delete("/groups/{groupId}/practices/{practiceId}", GROUP_ID, PRACTICE_ID).with(csrf()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  private MockHttpServletRequestBuilder deleteRequest() {
    return delete("/groups/{groupId}/practices/{practiceId}", GROUP_ID, PRACTICE_ID)
        .with(csrf())
        .cookie(new Cookie("access_token", jwtProvider.createAccessToken(REQUESTER_ID.toString())));
  }
}
