package com.orbone.server.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.orbone.server.auth.captcha.CaptchaVerifier;
import com.orbone.server.auth.cookie.AuthCookieProperties;
import com.orbone.server.auth.cookie.AuthCookieService;
import com.orbone.server.auth.dto.LoginRequest;
import com.orbone.server.auth.dto.MessageResponse;
import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.auth.ratelimit.AuthRateLimitService;
import com.orbone.server.auth.service.LoginResult;
import com.orbone.server.auth.service.LoginService;
import com.orbone.server.auth.service.LogoutService;
import com.orbone.server.auth.service.RegisterService;
import com.orbone.server.auth.service.TokenRefreshService;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AuthControllerLoginTests {

  @Test
  @SuppressWarnings("unchecked")
  void loginSetsJwtAccessCookieWhenLoginServiceIsAvailable() {
    AuthCookieService authCookieService = new AuthCookieService(authCookieProperties());
    JwtProvider jwtProvider = mock(JwtProvider.class);
    LoginService loginService = mock(LoginService.class);
    ObjectProvider<LoginService> loginServiceProvider = mock(ObjectProvider.class);
    ObjectProvider<RegisterService> registerServiceProvider = mock(ObjectProvider.class);
    ObjectProvider<TokenRefreshService> tokenRefreshServiceProvider = mock(ObjectProvider.class);
    ObjectProvider<LogoutService> logoutServiceProvider = mock(ObjectProvider.class);
    AuthRateLimitService authRateLimitService = mock(AuthRateLimitService.class);
    CaptchaVerifier captchaVerifier = mock(CaptchaVerifier.class);
    AuthController authController =
        new AuthController(
            authCookieService,
            jwtProvider,
            loginServiceProvider,
            registerServiceProvider,
            tokenRefreshServiceProvider,
            logoutServiceProvider,
            authRateLimitService,
            captchaVerifier);
    LoginRequest request = loginRequest();
    MockHttpServletRequest servletRequest = new MockHttpServletRequest();
    MockHttpServletResponse servletResponse = new MockHttpServletResponse();

    when(loginServiceProvider.getIfAvailable()).thenReturn(loginService);
    when(loginService.login(request))
        .thenReturn(new LoginResult("real-jwt-access-token", "real-refresh-token"));

    ResponseEntity<MessageResponse> response =
        authController.login(request, servletRequest, servletResponse);

    assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().message()).isEqualTo("Login successful");

    List<String> cookies = servletResponse.getHeaders(HttpHeaders.SET_COOKIE);
    assertThat(cookies).hasSize(2);
    assertThat(cookies)
        .anySatisfy(
            cookie -> {
              assertThat(cookie).contains("access_token=real-jwt-access-token");
              assertThat(cookie).contains("Max-Age=1800");
            });
    assertThat(cookies)
        .anySatisfy(
            cookie -> {
              assertThat(cookie).contains("refresh_token=real-refresh-token");
              assertThat(cookie).contains("Max-Age=604800");
            });
  }

  private static LoginRequest loginRequest() {
    LoginRequest request = new LoginRequest();
    request.setEmail("test@example.com");
    request.setPassword("password123!");
    request.setCaptchaToken("captcha-token");
    return request;
  }

  private static AuthCookieProperties authCookieProperties() {
    AuthCookieProperties properties = new AuthCookieProperties();
    properties.setAccessMaxAge(Duration.ofMinutes(30));
    properties.setRefreshMaxAge(Duration.ofDays(7));
    return properties;
  }
}
