package com.orbone.server.common.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.orbone.server.auth.captcha.CaptchaInvalidException;
import com.orbone.server.auth.captcha.CaptchaVerifier;
import com.orbone.server.auth.ratelimit.AuthRateLimitService;
import com.orbone.server.common.ratelimit.RateLimitExceededException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = "app.audit.abuse.enabled=true")
@AutoConfigureMockMvc
class AbuseAuditIntegrationTests {

  @Autowired private MockMvc mockMvc;
  @MockitoBean private CaptchaVerifier captchaVerifier;
  @MockitoBean private AuthRateLimitService authRateLimitService;
  @MockitoBean private AbuseAuditLogger auditLogger;

  @Test
  void logsCaptchaRejectionWithoutChangingApiResponse() throws Exception {
    doThrow(new CaptchaInvalidException())
        .when(captchaVerifier)
        .verify(eq("captcha-token"), eq("login"), any(HttpServletRequest.class));

    MvcResult response =
        mockMvc
            .perform(
                post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginBody()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("CAPTCHA_INVALID"))
            .andReturn();

    AbuseAuditEvent event = capturedEvent();
    assertThat(event.type()).isEqualTo(AbuseAuditType.CAPTCHA_REJECTED);
    assertThat(event.scope()).isEqualTo(AbuseAuditScope.LOGIN);
    assertThat(event.status()).isEqualTo(400);
    assertThat(event.requestId()).isEqualTo(response.getResponse().getHeader("X-Request-Id"));
  }

  @Test
  void logsRateLimitRejectionWithoutChangingRetryAfter() throws Exception {
    doThrow(new RateLimitExceededException(42))
        .when(authRateLimitService)
        .checkLogin(eq("test@example.com"), any(HttpServletRequest.class));

    MvcResult response =
        mockMvc
            .perform(
                post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginBody()))
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.code").value("RATE_LIMITED"))
            .andReturn();

    AbuseAuditEvent event = capturedEvent();
    assertThat(event.type()).isEqualTo(AbuseAuditType.RATE_LIMIT_REJECTED);
    assertThat(event.scope()).isEqualTo(AbuseAuditScope.LOGIN);
    assertThat(event.status()).isEqualTo(429);
    assertThat(event.requestId()).isEqualTo(response.getResponse().getHeader("X-Request-Id"));
    assertThat(response.getResponse().getHeader("Retry-After")).isEqualTo("42");
  }

  @Test
  void doesNotMislabelOrdinaryValidationErrorAsCaptchaFailure() throws Exception {
    mockMvc
        .perform(
            post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"invalid\",\"password\":\"password123!\"}"))
        .andExpect(status().isBadRequest());

    verify(auditLogger, never()).log(any());
  }

  private AbuseAuditEvent capturedEvent() {
    ArgumentCaptor<AbuseAuditEvent> captor = ArgumentCaptor.forClass(AbuseAuditEvent.class);
    verify(auditLogger).log(captor.capture());
    return captor.getValue();
  }

  private String loginBody() {
    return "{\"email\":\"test@example.com\",\"password\":\"password123!\",\"captchaToken\":\"captcha-token\"}";
  }
}
