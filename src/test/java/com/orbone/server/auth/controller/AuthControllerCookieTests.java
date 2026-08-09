package com.orbone.server.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
    properties = {
      "app.auth.cookie.secure=true",
      "app.auth.cookie.http-only=true",
      "app.auth.cookie.same-site=Lax",
      "app.auth.cookie.domain="
    })
@AutoConfigureMockMvc
class AuthControllerCookieTests {

  private static final String MOCK_USER_ID = "550e8400-e29b-41d4-a716-446655440000";

  @Autowired private MockMvc mockMvc;

  @Autowired private JwtProvider jwtProvider;

  @Test
  void registerReturnsMockSuccessResponse() throws Exception {
    mockMvc
        .perform(
            post("/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                                {
                                  "email": "test@example.com",
                                  "password": "password123!",
                                  "nickname": "tester"
                                }
                                """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.message").value("Registration successful"));
  }

  @Test
  void loginSetsAuthCookies() throws Exception {
    List<String> cookies =
        mockMvc
            .perform(
                post("/auth/login")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """
                                {
                                  "email": "test@example.com",
                                  "password": "password123!"
                                }
                                """))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getHeaders(HttpHeaders.SET_COOKIE);

    assertThat(cookies).hasSize(2);
    assertThat(cookies)
        .anySatisfy(
            cookie -> {
              assertThat(cookie).contains("access_token=");
              assertThat(cookie).contains("Path=/");
              assertThat(cookie).contains("Max-Age=1800");
              assertSecureHostOnlyCookie(cookie);
            });
    assertMockAccessToken(cookies);
    assertThat(cookies)
        .anySatisfy(
            cookie -> {
              assertThat(cookie).contains("refresh_token=mock-refresh-token");
              assertThat(cookie).contains("Path=/");
              assertThat(cookie).contains("Max-Age=604800");
              assertSecureHostOnlyCookie(cookie);
            });
  }

  @Test
  void refreshSetsMockAuthCookies() throws Exception {
    List<String> cookies =
        mockMvc
            .perform(post("/auth/refresh").with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value("Token refreshed"))
            .andReturn()
            .getResponse()
            .getHeaders(HttpHeaders.SET_COOKIE);

    assertThat(cookies).hasSize(2);
    assertThat(cookies)
        .anySatisfy(
            cookie -> {
              assertThat(cookie).contains("access_token=");
              assertThat(cookie).contains("Path=/");
              assertThat(cookie).contains("Max-Age=1800");
              assertSecureHostOnlyCookie(cookie);
            });
    assertMockAccessToken(cookies);
    assertThat(cookies)
        .anySatisfy(
            cookie -> {
              assertThat(cookie).contains("refresh_token=mock-refresh-token");
              assertThat(cookie).contains("Path=/");
              assertThat(cookie).contains("Max-Age=604800");
              assertSecureHostOnlyCookie(cookie);
            });
  }

  @Test
  void logoutClearsAuthCookies() throws Exception {
    List<String> cookies =
        mockMvc
            .perform(post("/auth/logout").with(csrf()))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getHeaders(HttpHeaders.SET_COOKIE);

    assertThat(cookies).hasSize(2);
    assertThat(cookies)
        .anySatisfy(
            cookie -> {
              assertThat(cookie).contains("access_token=");
              assertThat(cookie).contains("Max-Age=0");
              assertSecureHostOnlyCookie(cookie);
            });
    assertThat(cookies)
        .anySatisfy(
            cookie -> {
              assertThat(cookie).contains("refresh_token=");
              assertThat(cookie).contains("Max-Age=0");
              assertSecureHostOnlyCookie(cookie);
            });
  }

  private void assertMockAccessToken(List<String> cookies) {
    String accessToken =
        cookies.stream()
            .filter(cookie -> cookie.startsWith("access_token="))
            .map(cookie -> cookie.substring("access_token=".length(), cookie.indexOf(';')))
            .findFirst()
            .orElseThrow();

    assertThat(jwtProvider.validateToken(accessToken)).isTrue();
    assertThat(jwtProvider.getSubject(accessToken)).isEqualTo(MOCK_USER_ID);
  }

  private void assertSecureHostOnlyCookie(String cookie) {
    assertThat(cookie).contains("Secure");
    assertThat(cookie).contains("HttpOnly");
    assertThat(cookie).contains("SameSite=Lax");
    assertThat(cookie).doesNotContain("Domain=");
  }
}
