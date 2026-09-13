package com.orbone.server.auth.ratelimit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.jwt.JwtProvider;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(
    properties = {
      "app.rate-limit.enabled=true",
      "app.rate-limit.login-ip.limits[0].maximum-requests=100",
      "app.rate-limit.login-ip.limits[0].duration=PT1M",
      "app.rate-limit.login-account.limits[0].maximum-requests=2",
      "app.rate-limit.login-account.limits[0].duration=PT5M",
      "app.rate-limit.register.limits[0].maximum-requests=2",
      "app.rate-limit.register.limits[0].duration=PT10M",
      "app.rate-limit.register.limits[1].maximum-requests=100",
      "app.rate-limit.register.limits[1].duration=P1D",
      "app.rate-limit.refresh.limits[0].maximum-requests=2",
      "app.rate-limit.refresh.limits[0].duration=PT1M",
      "app.rate-limit.account-sensitive.limits[0].maximum-requests=2",
      "app.rate-limit.account-sensitive.limits[0].duration=PT1M",
      "app.rate-limit.account-sensitive.limits[1].maximum-requests=100",
      "app.rate-limit.account-sensitive.limits[1].duration=PT1H"
    })
@AutoConfigureMockMvc
class AuthRateLimitIntegrationTests {

  @Autowired private MockMvc mockMvc;

  @Autowired private JwtProvider jwtProvider;

  @Test
  void loginLimitsNormalizedEmailAcrossClientIps() throws Exception {
    mockMvc.perform(login("User@Example.com", "192.0.2.11")).andExpect(status().isOk());
    mockMvc.perform(login("user@example.com", "192.0.2.12")).andExpect(status().isOk());

    mockMvc
        .perform(login("user@example.com", "192.0.2.13"))
        .andExpect(status().isTooManyRequests())
        .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
        .andExpect(jsonPath("$.code").value("RATE_LIMITED"));
  }

  @Test
  void registerLimitsAttemptsByClientIp() throws Exception {
    mockMvc.perform(register("first@example.com", "192.0.2.21")).andExpect(status().isCreated());
    mockMvc.perform(register("second@example.com", "192.0.2.21")).andExpect(status().isCreated());

    mockMvc
        .perform(register("third@example.com", "192.0.2.21"))
        .andExpect(status().isTooManyRequests())
        .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
        .andExpect(jsonPath("$.code").value("RATE_LIMITED"));
  }

  @Test
  void refreshLimitsMissingTokensByClientIp() throws Exception {
    mockMvc.perform(refresh("192.0.2.31")).andExpect(status().isOk());
    mockMvc.perform(refresh("192.0.2.31")).andExpect(status().isOk());

    mockMvc
        .perform(refresh("192.0.2.31"))
        .andExpect(status().isTooManyRequests())
        .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
        .andExpect(jsonPath("$.code").value("RATE_LIMITED"));
  }

  @Test
  void interceptorReturnsStructuredRateLimitResponse() throws Exception {
    String userId = "10000000-0000-0000-0000-000000000001";
    Cookie accessToken = new Cookie("access_token", jwtProvider.createAccessToken(userId));
    mockMvc.perform(changePassword(accessToken, "192.0.2.41")).andExpect(status().isOk());
    mockMvc.perform(changePassword(accessToken, "192.0.2.41")).andExpect(status().isOk());

    mockMvc
        .perform(changePassword(accessToken, "192.0.2.41"))
        .andExpect(status().isTooManyRequests())
        .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
        .andExpect(jsonPath("$.code").value("RATE_LIMITED"));
  }

  private MockHttpServletRequestBuilder login(String email, String remoteAddress) {
    return post("/auth/login")
        .with(request -> setRemoteAddress(request, remoteAddress))
        .contentType(MediaType.APPLICATION_JSON)
        .content(
            """
            {
              "email": "%s",
              "password": "password123!",
              "captchaToken": "captcha-token"
            }
            """
                .formatted(email));
  }

  private MockHttpServletRequestBuilder register(String email, String remoteAddress) {
    return post("/auth/register")
        .with(request -> setRemoteAddress(request, remoteAddress))
        .contentType(MediaType.APPLICATION_JSON)
        .content(
            """
            {
              "email": "%s",
              "password": "password123!",
              "nickname": "tester",
              "captchaToken": "captcha-token"
            }
            """
                .formatted(email));
  }

  private MockHttpServletRequestBuilder refresh(String remoteAddress) {
    return post("/auth/refresh").with(request -> setRemoteAddress(request, remoteAddress));
  }

  private MockHttpServletRequestBuilder changePassword(Cookie accessToken, String remoteAddress) {
    return patch("/users/me/password")
        .with(request -> setRemoteAddress(request, remoteAddress))
        .cookie(accessToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content(
            """
            {
              "currentPassword": "password123!",
              "newPassword": "new-password123!"
            }
            """);
  }

  private org.springframework.mock.web.MockHttpServletRequest setRemoteAddress(
      org.springframework.mock.web.MockHttpServletRequest request, String remoteAddress) {
    request.setRemoteAddr(remoteAddress);
    return request;
  }
}
