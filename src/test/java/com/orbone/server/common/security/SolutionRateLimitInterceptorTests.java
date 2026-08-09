package com.orbone.server.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class SolutionRateLimitInterceptorTests {

  private static final String USER_ID = "10000000-0000-0000-0000-000000000001";

  @AfterEach
  void clearSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void createSolutionAllowsThreeRequestsPerMinuteAndThenReturns429() throws Exception {
    SolutionRateLimitInterceptor interceptor = new SolutionRateLimitInterceptor(objectMapper());
    authenticate();

    for (int index = 0; index < 3; index++) {
      assertThat(
              interceptor.preHandle(
                  request("POST", "/solutions"), new MockHttpServletResponse(), null))
          .isTrue();
    }

    MockHttpServletResponse response = new MockHttpServletResponse();
    assertThat(interceptor.preHandle(request("POST", "/solutions"), response, null)).isFalse();
    assertThat(response.getStatus()).isEqualTo(429);
    assertThat(response.getHeader("Retry-After")).isNotBlank();
    assertThat(response.getContentAsString()).contains("RATE_LIMITED");
  }

  @Test
  void updateSolutionAllowsTenRequestsPerMinuteAndThenReturns429() throws Exception {
    SolutionRateLimitInterceptor interceptor = new SolutionRateLimitInterceptor(objectMapper());
    authenticate();

    for (int index = 0; index < 10; index++) {
      assertThat(
              interceptor.preHandle(
                  request("PUT", "/solutions/10000000-0000-0000-0000-000000000002"),
                  new MockHttpServletResponse(),
                  null))
          .isTrue();
    }

    MockHttpServletResponse response = new MockHttpServletResponse();
    assertThat(
            interceptor.preHandle(
                request("PUT", "/solutions/10000000-0000-0000-0000-000000000002"), response, null))
        .isFalse();
    assertThat(response.getStatus()).isEqualTo(429);
  }

  @Test
  void listSolutionIsNotRateLimited() throws Exception {
    SolutionRateLimitInterceptor interceptor = new SolutionRateLimitInterceptor(objectMapper());
    authenticate();

    for (int index = 0; index < 20; index++) {
      assertThat(
              interceptor.preHandle(
                  request("GET", "/solutions"), new MockHttpServletResponse(), null))
          .isTrue();
    }
  }

  private void authenticate() {
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(USER_ID, null, List.of()));
  }

  private ObjectMapper objectMapper() {
    return new ObjectMapper().findAndRegisterModules();
  }

  private MockHttpServletRequest request(String method, String requestUri) {
    MockHttpServletRequest request = new MockHttpServletRequest(method, requestUri);
    request.setRequestURI(requestUri);
    return request;
  }
}
