package com.orbone.server.solution.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.solution.dto.SolutionDetailResponse;
import com.orbone.server.solution.dto.SolutionUpdateRequest;
import com.orbone.server.solution.service.SolutionForbiddenException;
import com.orbone.server.solution.service.SolutionNotFoundException;
import com.orbone.server.solution.service.SolutionService;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class SolutionUpdateIntegrationTests {

  private static final String AUTHOR_ID = "20000000-0000-0000-0000-000000000001";
  private static final String OTHER_USER_ID = "20000000-0000-0000-0000-000000000003";
  private static final UUID SOLUTION_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtProvider jwtProvider;
  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private SolutionService solutionService;

  @Test
  void updateSolutionReturnsUpdatedDetailForAuthor() throws Exception {
    SolutionUpdateRequest request =
        new SolutionUpdateRequest("Kotlin", "fun main() {}", true, false, 512, 10, "수정된 풀이");
    when(solutionService.updateSolution(AUTHOR_ID, SOLUTION_ID, request))
        .thenReturn(
            new SolutionDetailResponse(
                SOLUTION_ID,
                UUID.randomUUID(),
                AUTHOR_ID,
                "algo_master",
                "Kotlin",
                "fun main() {}",
                "수정된 풀이",
                true,
                false,
                512,
                10,
                LocalDateTime.of(2026, 8, 1, 0, 0),
                LocalDateTime.of(2026, 8, 6, 0, 0)));

    mockMvc
        .perform(putRequest().content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.solutionId").value(SOLUTION_ID.toString()))
        .andExpect(jsonPath("$.authorNickname").value("algo_master"))
        .andExpect(jsonPath("$.language").value("Kotlin"))
        .andExpect(jsonPath("$.description").value("수정된 풀이"));

    verify(solutionService).updateSolution(AUTHOR_ID, SOLUTION_ID, request);
  }

  @Test
  void updateSolutionRejectsOtherUsersPublicSolution() throws Exception {
    doThrow(new SolutionForbiddenException("작성자만 풀이를 수정할 수 있습니다."))
        .when(solutionService)
        .updateSolution(OTHER_USER_ID, SOLUTION_ID, updateRequest());

    mockMvc
        .perform(
            putRequest(OTHER_USER_ID).content(objectMapper.writeValueAsString(updateRequest())))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void updateSolutionHidesOtherUsersDraftSolution() throws Exception {
    doThrow(new SolutionNotFoundException("풀이를 찾을 수 없습니다."))
        .when(solutionService)
        .updateSolution(OTHER_USER_ID, SOLUTION_ID, updateRequest());

    mockMvc
        .perform(
            putRequest(OTHER_USER_ID).content(objectMapper.writeValueAsString(updateRequest())))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("SOLUTION_NOT_FOUND"));
  }

  @Test
  void updateSolutionWithoutAuthenticationReturnsUnauthorized() throws Exception {
    mockMvc
        .perform(
            put("/solutions/{solutionId}", SOLUTION_ID)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest())))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  @Test
  void updateSolutionRejectsMissingRequiredFields() throws Exception {
    mockMvc
        .perform(putRequest().content("{\"language\":\"Java\",\"code\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_FIELD"));
  }

  @Test
  void deleteSolutionSchedulesDeletionForAuthor() throws Exception {
    mockMvc.perform(deleteRequest()).andExpect(status().isNoContent());

    verify(solutionService).deleteSolution(AUTHOR_ID, SOLUTION_ID);
  }

  @Test
  void deleteSolutionRejectsOtherUsersPublicSolution() throws Exception {
    doThrow(new SolutionForbiddenException("작성자만 풀이를 삭제할 수 있습니다."))
        .when(solutionService)
        .deleteSolution(OTHER_USER_ID, SOLUTION_ID);

    mockMvc
        .perform(deleteRequest(OTHER_USER_ID))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void restoreSolutionRestoresDeletionWithinGracePeriod() throws Exception {
    mockMvc.perform(restoreRequest()).andExpect(status().isNoContent());

    verify(solutionService).restoreSolution(AUTHOR_ID, SOLUTION_ID);
  }

  @Test
  void restoreSolutionReturnsNotFoundAfterGracePeriod() throws Exception {
    doThrow(new SolutionNotFoundException("풀이를 찾을 수 없습니다."))
        .when(solutionService)
        .restoreSolution(AUTHOR_ID, SOLUTION_ID);

    mockMvc
        .perform(restoreRequest())
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("SOLUTION_NOT_FOUND"));
  }

  private MockHttpServletRequestBuilder putRequest() {
    return putRequest(AUTHOR_ID);
  }

  private MockHttpServletRequestBuilder putRequest(String userId) {
    return put("/solutions/{solutionId}", SOLUTION_ID)
        .with(csrf())
        .cookie(new Cookie("access_token", jwtProvider.createAccessToken(userId)))
        .contentType(MediaType.APPLICATION_JSON);
  }

  private MockHttpServletRequestBuilder deleteRequest() {
    return deleteRequest(AUTHOR_ID);
  }

  private MockHttpServletRequestBuilder deleteRequest(String userId) {
    return delete("/solutions/{solutionId}", SOLUTION_ID)
        .with(csrf())
        .cookie(new Cookie("access_token", jwtProvider.createAccessToken(userId)));
  }

  private MockHttpServletRequestBuilder restoreRequest() {
    return post("/solutions/{solutionId}/restore", SOLUTION_ID)
        .with(csrf())
        .cookie(new Cookie("access_token", jwtProvider.createAccessToken(AUTHOR_ID)));
  }

  private SolutionUpdateRequest updateRequest() {
    return new SolutionUpdateRequest("Java", "class Main {}", true, false, null, null, null);
  }
}
