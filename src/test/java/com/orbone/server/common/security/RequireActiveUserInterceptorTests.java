package com.orbone.server.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.orbone.server.auth.repository.UserAccountRepository;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.method.HandlerMethod;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class RequireActiveUserInterceptorTests {

  private static final String USER_ID = "00000000-0000-0000-0000-000000000001";

  private final ObjectProvider<UserAccountRepository> userAccountRepositoryProvider =
      mock(ObjectProvider.class);
  private final UserAccountRepository userAccountRepository = mock(UserAccountRepository.class);
  private final RequireActiveUserInterceptor interceptor =
      new RequireActiveUserInterceptor(userAccountRepositoryProvider, objectMapper());

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void unannotatedHandlerDoesNotCheckUser() throws Exception {
    HandlerMethod handlerMethod = handlerMethod("publicEndpoint");

    boolean result = interceptor.preHandle(request(), response(), handlerMethod);

    assertThat(result).isTrue();
    verify(userAccountRepositoryProvider, never()).getIfAvailable();
  }

  @Test
  void annotatedHandlerAllowsRequestWhenRepositoryIsUnavailable() throws Exception {
    when(userAccountRepositoryProvider.getIfAvailable()).thenReturn(null);

    boolean result =
        interceptor.preHandle(request(), response(), handlerMethod("protectedEndpoint"));

    assertThat(result).isTrue();
  }

  @Test
  void annotatedHandlerAllowsRequestWhenUserExists() throws Exception {
    setAuthentication(USER_ID);
    when(userAccountRepositoryProvider.getIfAvailable()).thenReturn(userAccountRepository);
    when(userAccountRepository.existsById(USER_ID)).thenReturn(true);

    boolean result =
        interceptor.preHandle(request(), response(), handlerMethod("protectedEndpoint"));

    assertThat(result).isTrue();
    verify(userAccountRepository).existsById(USER_ID);
  }

  @Test
  void classAnnotatedHandlerRequiresActiveUser() throws Exception {
    setAuthentication(USER_ID);
    when(userAccountRepositoryProvider.getIfAvailable()).thenReturn(userAccountRepository);
    when(userAccountRepository.existsById(USER_ID)).thenReturn(true);

    HandlerMethod handlerMethod =
        new HandlerMethod(
            new ClassProtectedController(),
            ClassProtectedController.class.getDeclaredMethod("protectedEndpoint"));

    boolean result = interceptor.preHandle(request(), response(), handlerMethod);

    assertThat(result).isTrue();
    verify(userAccountRepository).existsById(USER_ID);
  }

  @Test
  void annotatedHandlerReturnsUnauthenticatedWhenUserDoesNotExist() throws Exception {
    setAuthentication(USER_ID);
    MockHttpServletResponse response = response();
    when(userAccountRepositoryProvider.getIfAvailable()).thenReturn(userAccountRepository);
    when(userAccountRepository.existsById(USER_ID)).thenReturn(false);

    boolean result = interceptor.preHandle(request(), response, handlerMethod("protectedEndpoint"));

    assertThat(result).isFalse();
    assertThat(response.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
    assertThat(response.getContentAsString()).contains("\"code\":\"UNAUTHENTICATED\"");
    assertThat(response.getContentAsString()).contains("\"message\":\"인증이 필요합니다.\"");
  }

  @Test
  void annotatedHandlerReturnsUnauthenticatedWhenAuthenticationIsMissing() throws Exception {
    MockHttpServletResponse response = response();
    when(userAccountRepositoryProvider.getIfAvailable()).thenReturn(userAccountRepository);

    boolean result = interceptor.preHandle(request(), response, handlerMethod("protectedEndpoint"));

    assertThat(result).isFalse();
    assertThat(response.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
    verify(userAccountRepository, never()).existsById(USER_ID);
  }

  private static void setAuthentication(String userId) {
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(userId, null, List.of()));
  }

  private static MockHttpServletRequest request() {
    return new MockHttpServletRequest();
  }

  private static MockHttpServletResponse response() {
    return new MockHttpServletResponse();
  }

  private static ObjectMapper objectMapper() {
    return JsonMapper.builder().build();
  }

  private static HandlerMethod handlerMethod(String methodName) throws NoSuchMethodException {
    TestController controller = new TestController();
    return new HandlerMethod(controller, TestController.class.getDeclaredMethod(methodName));
  }

  private static class TestController {

    @RequireActiveUser
    void protectedEndpoint() {}

    void publicEndpoint() {}
  }

  @RequireActiveUser
  private static class ClassProtectedController {

    void protectedEndpoint() {}
  }
}
