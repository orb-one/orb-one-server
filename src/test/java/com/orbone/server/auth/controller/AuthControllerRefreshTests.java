package com.orbone.server.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.orbone.server.auth.cookie.AuthCookieProperties;
import com.orbone.server.auth.cookie.AuthCookieService;
import com.orbone.server.auth.dto.MessageResponse;
import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.auth.service.LoginResult;
import com.orbone.server.auth.service.LoginService;
import com.orbone.server.auth.service.LogoutService;
import com.orbone.server.auth.service.RegisterService;
import com.orbone.server.auth.service.TokenRefreshService;

import jakarta.servlet.http.Cookie;

class AuthControllerRefreshTests {

    @Test
    @SuppressWarnings("unchecked")
    void refreshSetsRotatedAuthCookiesWhenRefreshServiceIsAvailable() {
        AuthCookieService authCookieService =
                new AuthCookieService(authCookieProperties());
        JwtProvider jwtProvider = mock(JwtProvider.class);
        ObjectProvider<LoginService> loginServiceProvider =
                mock(ObjectProvider.class);
        ObjectProvider<RegisterService> registerServiceProvider =
                mock(ObjectProvider.class);
        ObjectProvider<TokenRefreshService> tokenRefreshServiceProvider =
                mock(ObjectProvider.class);
        ObjectProvider<LogoutService> logoutServiceProvider =
                mock(ObjectProvider.class);
        TokenRefreshService tokenRefreshService =
                mock(TokenRefreshService.class);
        AuthController authController = new AuthController(
                authCookieService,
                jwtProvider,
                loginServiceProvider,
                registerServiceProvider,
                tokenRefreshServiceProvider,
                logoutServiceProvider);
        MockHttpServletRequest servletRequest =
                new MockHttpServletRequest();
        MockHttpServletResponse servletResponse =
                new MockHttpServletResponse();
        servletRequest.setCookies(
                new Cookie("refresh_token", "current-refresh-token"));

        when(tokenRefreshServiceProvider.getIfAvailable())
                .thenReturn(tokenRefreshService);
        when(tokenRefreshService.refresh("current-refresh-token"))
                .thenReturn(new LoginResult(
                        "new-access-token",
                        "new-refresh-token"));

        ResponseEntity<MessageResponse> response =
                authController.refresh(servletRequest, servletResponse);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message())
                .isEqualTo("Token refreshed");

        List<String> cookies =
                servletResponse.getHeaders(HttpHeaders.SET_COOKIE);
        assertThat(cookies).hasSize(2);
        assertThat(cookies).anySatisfy(cookie -> {
            assertThat(cookie).contains("access_token=new-access-token");
            assertThat(cookie).contains("Max-Age=1800");
        });
        assertThat(cookies).anySatisfy(cookie -> {
            assertThat(cookie).contains("refresh_token=new-refresh-token");
            assertThat(cookie).contains("Max-Age=604800");
        });
    }

    private static AuthCookieProperties authCookieProperties() {
        AuthCookieProperties properties = new AuthCookieProperties();
        properties.setAccessMaxAge(Duration.ofMinutes(30));
        properties.setRefreshMaxAge(Duration.ofDays(7));
        return properties;
    }
}
