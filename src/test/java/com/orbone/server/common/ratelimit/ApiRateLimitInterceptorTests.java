package com.orbone.server.common.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class ApiRateLimitInterceptorTests {

  private static final String USER_ID = "10000000-0000-0000-0000-000000000001";

  @AfterEach
  void clearSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void limitsSolutionCreateUsingConfiguredPolicy() {
    ApiRateLimitInterceptor interceptor = interceptor(1);
    authenticate(USER_ID);

    assertThat(interceptor.preHandle(request("POST", "/solutions"), response(), null)).isTrue();

    assertThatThrownBy(() -> interceptor.preHandle(request("POST", "/solutions"), response(), null))
        .isInstanceOf(RateLimitExceededException.class);
  }

  @Test
  void separatesGroupChangesByGroupId() {
    ApiRateLimitInterceptor interceptor = interceptor(1);
    authenticate(USER_ID);
    String firstGroup = "/groups/10000000-0000-0000-0000-000000000010";
    String secondGroup = "/groups/10000000-0000-0000-0000-000000000020";

    interceptor.preHandle(request("PATCH", firstGroup), response(), null);

    assertThatCode(() -> interceptor.preHandle(request("PATCH", secondGroup), response(), null))
        .doesNotThrowAnyException();
    assertThatThrownBy(() -> interceptor.preHandle(request("PATCH", firstGroup), response(), null))
        .isInstanceOf(RateLimitExceededException.class);
  }

  @Test
  void accountSensitiveIpLimitAppliesAcrossUsers() throws Exception {
    ApiRateLimitInterceptor interceptor = interceptor(1);
    MockHttpServletRequest firstRequest = request("DELETE", "/users/me");
    firstRequest.setRemoteAddr("192.0.2.10");
    authenticate(USER_ID);
    interceptor.preHandle(firstRequest, response(), null);

    authenticate("10000000-0000-0000-0000-000000000002");
    MockHttpServletRequest secondRequest = request("DELETE", "/users/me");
    secondRequest.setRemoteAddr("192.0.2.10");

    assertThatThrownBy(() -> interceptor.preHandle(secondRequest, response(), null))
        .isInstanceOf(RateLimitExceededException.class);
  }

  @Test
  void doesNotLimitReadRequests() {
    ApiRateLimitInterceptor interceptor = interceptor(1);
    authenticate(USER_ID);

    for (int index = 0; index < 10; index++) {
      assertThatCode(() -> interceptor.preHandle(request("GET", "/solutions"), response(), null))
          .doesNotThrowAnyException();
    }
  }

  @ParameterizedTest
  @CsvSource({
    "PUT, /solutions/10000000-0000-0000-0000-000000000010",
    "DELETE, /solutions/10000000-0000-0000-0000-000000000010",
    "POST, /solutions/10000000-0000-0000-0000-000000000010/restore",
    "POST, /groups",
    "POST, /groups/10000000-0000-0000-0000-000000000010/members",
    "DELETE, /groups/10000000-0000-0000-0000-000000000010/members/me",
    "DELETE, /groups/10000000-0000-0000-0000-000000000010/members/10000000-0000-0000-0000-000000000020",
    "PATCH, /groups/10000000-0000-0000-0000-000000000010/owner",
    "DELETE, /groups/10000000-0000-0000-0000-000000000010"
  })
  void limitsEveryConfiguredMutationPath(String method, String path) {
    ApiRateLimitInterceptor interceptor = interceptor(1);
    authenticate(USER_ID);
    interceptor.preHandle(request(method, path), response(), null);

    assertThatThrownBy(() -> interceptor.preHandle(request(method, path), response(), null))
        .isInstanceOf(RateLimitExceededException.class);
  }

  @Test
  void defersProblemSetAndPracticeMutationLimits() {
    ApiRateLimitInterceptor interceptor = interceptor(1);
    authenticate(USER_ID);

    for (int index = 0; index < 3; index++) {
      assertThatCode(
              () ->
                  interceptor.preHandle(
                      request("POST", "/groups/10000000-0000-0000-0000-000000000010/problem-sets"),
                      response(),
                      null))
          .doesNotThrowAnyException();
      assertThatCode(
              () ->
                  interceptor.preHandle(
                      request("POST", "/groups/10000000-0000-0000-0000-000000000010/practices"),
                      response(),
                      null))
          .doesNotThrowAnyException();
    }
  }

  private ApiRateLimitInterceptor interceptor(int maximumRequests) {
    RateLimitProperties properties = RateLimitTestProperties.withLimit(maximumRequests);
    RateLimiter rateLimiter =
        new RateLimiter(true, Caffeine.newBuilder().build(), Clock.systemUTC());
    return new ApiRateLimitInterceptor(rateLimiter, properties, new ClientIpResolver(properties));
  }

  private void authenticate(String userId) {
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(userId, null, List.of()));
  }

  private MockHttpServletRequest request(String method, String uri) {
    MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
    request.setRequestURI(uri);
    return request;
  }

  private MockHttpServletResponse response() {
    return new MockHttpServletResponse();
  }
}
