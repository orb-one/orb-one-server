package com.orbone.server.common.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.orbone.server.common.error.RequestIdContext;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@ExtendWith(OutputCaptureExtension.class)
class AbuseAuditFilterTests {

  private final AbuseAuditLogger auditLogger = mock(AbuseAuditLogger.class);

  @AfterEach
  void clearRequestId() {
    RequestIdContext.clear();
  }

  @Test
  void logsMarkedCaptchaFailureWithFixedScope() throws ServletException, IOException {
    RequestIdContext.set("request-id");
    MockHttpServletRequest request = request("/auth/login");
    AbuseAuditFilter filter = new AbuseAuditFilter(auditLogger);

    filter.doFilter(
        request,
        new MockHttpServletResponse(),
        (servletRequest, servletResponse) -> {
          AbuseAuditMarker.mark(request, AbuseAuditType.CAPTCHA_REJECTED);
          ((MockHttpServletResponse) servletResponse).setStatus(400);
        });

    AbuseAuditEvent event = capturedEvent();
    assertThat(event.type()).isEqualTo(AbuseAuditType.CAPTCHA_REJECTED);
    assertThat(event.scope()).isEqualTo(AbuseAuditScope.LOGIN);
    assertThat(event.status()).isEqualTo(400);
    assertThat(event.requestId()).isEqualTo("request-id");
    assertThat(event.durationMs()).isNotNegative();
  }

  @Test
  void logsRateLimitWithoutResourceIds() throws ServletException, IOException {
    MockHttpServletRequest request = request("/groups/550e8400-e29b-41d4-a716-446655440000");
    AbuseAuditFilter filter = new AbuseAuditFilter(auditLogger);

    filter.doFilter(
        request,
        new MockHttpServletResponse(),
        (servletRequest, servletResponse) -> {
          AbuseAuditMarker.mark(request, AbuseAuditType.RATE_LIMIT_REJECTED);
          ((MockHttpServletResponse) servletResponse).setStatus(429);
        });

    AbuseAuditEvent event = capturedEvent();
    assertThat(event.scope()).isEqualTo(AbuseAuditScope.GROUP);
    assertThat(event.status()).isEqualTo(429);
  }

  @Test
  void doesNotLogAnUnmarkedBadRequest() throws ServletException, IOException {
    new AbuseAuditFilter(auditLogger)
        .doFilter(request("/auth/login"), new MockHttpServletResponse(), new MockFilterChain());

    verify(auditLogger, never()).log(any());
  }

  @Test
  void doesNotLogSensitiveInput(CapturedOutput output) throws ServletException, IOException {
    MockHttpServletRequest request = request("/auth/register");
    request.addHeader("Cookie", "refresh_token=secret-cookie");
    request.setContentType("application/json");
    request.setContent(
        "{\"email\":\"sensitive@example.com\",\"captchaToken\":\"secret-captcha\"}"
            .getBytes(StandardCharsets.UTF_8));

    new AbuseAuditFilter(new AbuseAuditLogger())
        .doFilter(
            request,
            new MockHttpServletResponse(),
            (servletRequest, servletResponse) -> {
              AbuseAuditMarker.mark(request, AbuseAuditType.CAPTCHA_REJECTED);
              ((MockHttpServletResponse) servletResponse).setStatus(400);
            });

    assertThat(output)
        .contains("securityEvent=CAPTCHA_REJECTED scope=REGISTER")
        .doesNotContain("secret-cookie", "secret-captcha", "sensitive@example.com");
  }

  private MockHttpServletRequest request(String path) {
    return new MockHttpServletRequest("POST", path);
  }

  private AbuseAuditEvent capturedEvent() {
    ArgumentCaptor<AbuseAuditEvent> captor = ArgumentCaptor.forClass(AbuseAuditEvent.class);
    verify(auditLogger).log(captor.capture());
    return captor.getValue();
  }
}
