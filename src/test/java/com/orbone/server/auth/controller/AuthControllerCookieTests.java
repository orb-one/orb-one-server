package com.orbone.server.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerCookieTests {

  @Autowired private MockMvc mockMvc;

  @Test
  void registerReturnsMockSuccessResponse() throws Exception {
    mockMvc
        .perform(
            post("/auth/register")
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
              assertThat(cookie).contains("access_token=mock-access-token");
              assertThat(cookie).contains("Path=/");
              assertThat(cookie).contains("Max-Age=1800");
              assertThat(cookie).contains("HttpOnly");
              assertThat(cookie).contains("SameSite=Lax");
            });
    assertThat(cookies)
        .anySatisfy(
            cookie -> {
              assertThat(cookie).contains("refresh_token=mock-refresh-token");
              assertThat(cookie).contains("Path=/");
              assertThat(cookie).contains("Max-Age=604800");
              assertThat(cookie).contains("HttpOnly");
              assertThat(cookie).contains("SameSite=Lax");
            });
  }

  @Test
  void refreshSetsMockAuthCookies() throws Exception {
    List<String> cookies =
        mockMvc
            .perform(post("/auth/refresh"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value("Token refreshed"))
            .andReturn()
            .getResponse()
            .getHeaders(HttpHeaders.SET_COOKIE);

    assertThat(cookies).hasSize(2);
    assertThat(cookies)
        .anySatisfy(
            cookie -> {
              assertThat(cookie).contains("access_token=mock-access-token");
              assertThat(cookie).contains("Path=/");
              assertThat(cookie).contains("Max-Age=1800");
              assertThat(cookie).contains("HttpOnly");
              assertThat(cookie).contains("SameSite=Lax");
            });
    assertThat(cookies)
        .anySatisfy(
            cookie -> {
              assertThat(cookie).contains("refresh_token=mock-refresh-token");
              assertThat(cookie).contains("Path=/");
              assertThat(cookie).contains("Max-Age=604800");
              assertThat(cookie).contains("HttpOnly");
              assertThat(cookie).contains("SameSite=Lax");
            });
  }

  @Test
  void logoutClearsAuthCookies() throws Exception {
    List<String> cookies =
        mockMvc
            .perform(post("/auth/logout"))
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
              assertThat(cookie).contains("HttpOnly");
              assertThat(cookie).contains("SameSite=Lax");
            });
    assertThat(cookies)
        .anySatisfy(
            cookie -> {
              assertThat(cookie).contains("refresh_token=");
              assertThat(cookie).contains("Max-Age=0");
              assertThat(cookie).contains("HttpOnly");
              assertThat(cookie).contains("SameSite=Lax");
            });
  }
}
