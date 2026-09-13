package com.orbone.server.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.orbone.server.auth.captcha.CaptchaVerifier;
import com.orbone.server.auth.cookie.AuthCookieProperties;
import com.orbone.server.auth.cookie.AuthCookieService;
import com.orbone.server.auth.dto.MessageResponse;
import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.auth.ratelimit.AuthRateLimitService;
import com.orbone.server.auth.service.LoginService;
import com.orbone.server.auth.service.LogoutService;
import com.orbone.server.auth.service.RegisterService;
import com.orbone.server.auth.service.TokenRefreshService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AuthControllerLogoutTests {

  @Test
  @SuppressWarnings("unchecked")
  void logoutRevokesRefreshTokenAndClearsAuthCookies() {
    AuthCookieService authCookieService = new AuthCookieService(authCookieProperties());
    JwtProvider jwtProvider = mock(JwtProvider.class);
    ObjectProvider<LoginService> loginServiceProvider = mock(ObjectProvider.class);
    ObjectProvider<RegisterService> registerServiceProvider = mock(ObjectProvider.class);
    ObjectProvider<TokenRefreshService> tokenRefreshServiceProvider = mock(ObjectProvider.class);
    ObjectProvider<LogoutService> logoutServiceProvider = mock(ObjectProvider.class);
    AuthRateLimitService authRateLimitService = mock(AuthRateLimitService.class);
    CaptchaVerifier captchaVerifier = mock(CaptchaVerifier.class);
    LogoutService logoutService = mock(LogoutService.class);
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
    MockHttpServletRequest servletRequest = new MockHttpServletRequest();
    MockHttpServletResponse servletResponse = new MockHttpServletResponse();
    servletRequest.setCookies(new Cookie("refresh_token", "current-refresh-token"));

    when(logoutServiceProvider.getIfAvailable()).thenReturn(logoutService);

    ResponseEntity<MessageResponse> response =
        authController.logout(servletRequest, servletResponse);

    verify(logoutService).logout("current-refresh-token");
    assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().message()).isEqualTo("Logout successful");

    List<String> cookies = servletResponse.getHeaders(HttpHeaders.SET_COOKIE);
    assertThat(cookies).hasSize(2);
    assertThat(cookies)
        .anySatisfy(
            cookie -> {
              assertThat(cookie).contains("access_token=");
              assertThat(cookie).contains("Max-Age=0");
            });
    assertThat(cookies)
        .anySatisfy(
            cookie -> {
              assertThat(cookie).contains("refresh_token=");
              assertThat(cookie).contains("Max-Age=0");
            });
  }

  private static AuthCookieProperties authCookieProperties() {
    AuthCookieProperties properties = new AuthCookieProperties();
    properties.setAccessMaxAge(Duration.ofMinutes(30));
    properties.setRefreshMaxAge(Duration.ofDays(7));
    return properties;
  }
}
