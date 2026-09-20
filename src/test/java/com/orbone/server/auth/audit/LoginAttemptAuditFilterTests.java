package com.orbone.server.auth.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.orbone.server.common.error.RequestIdContext;
import com.orbone.server.common.ratelimit.ClientIpResolver;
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
class LoginAttemptAuditFilterTests {

  private final LoginAuditLogger auditLogger = mock(LoginAuditLogger.class);
  private final ClientIpResolver clientIpResolver = mock(ClientIpResolver.class);

  @AfterEach
  void clearRequestId() {
    RequestIdContext.clear();
  }

  @Test
  void logsSuccessfulLoginWithoutClientIpWhenIpLoggingIsDisabled()
      throws ServletException, IOException {
    LoginAttemptAuditFilter filter = filter(false);
    MockHttpServletRequest request = loginRequest();
    MockHttpServletResponse response = new MockHttpServletResponse();
    RequestIdContext.set("request-id");

    filter.doFilter(request, response, new MockFilterChain());

    LoginAuditEvent event = capturedEvent();
    assertThat(event.result()).isEqualTo(LoginAuditResult.SUCCESS);
    assertThat(event.status()).isEqualTo(200);
    assertThat(event.requestId()).isEqualTo("request-id");
    assertThat(event.clientIp()).isNull();
    assertThat(event.durationMs()).isNotNegative();
    verify(clientIpResolver, never()).resolve(request);
  }

  @Test
  void logsRejectedCredentialsWithClientIpWhenIpLoggingIsEnabled()
      throws ServletException, IOException {
    LoginAttemptAuditFilter filter = filter(true);
    MockHttpServletRequest request = loginRequest();
    MockHttpServletResponse response = new MockHttpServletResponse();
    when(clientIpResolver.resolve(request)).thenReturn("203.0.113.10");

    filter.doFilter(
        request,
        response,
        (servletRequest, servletResponse) ->
            ((MockHttpServletResponse) servletResponse).setStatus(401));

    LoginAuditEvent event = capturedEvent();
    assertThat(event.result()).isEqualTo(LoginAuditResult.REJECTED_CREDENTIALS);
    assertThat(event.status()).isEqualTo(401);
    assertThat(event.clientIp()).isEqualTo("203.0.113.10");
  }

  @Test
  void logsServerErrorWhenRequestEscapesFilterWithException() {
    LoginAttemptAuditFilter filter = filter(false);
    MockHttpServletRequest request = loginRequest();
    MockHttpServletResponse response = new MockHttpServletResponse();

    assertThatThrownBy(
            () ->
                filter.doFilter(
                    request,
                    response,
                    (servletRequest, servletResponse) -> {
                      throw new ServletException("test failure");
                    }))
        .isInstanceOf(ServletException.class);

    LoginAuditEvent event = capturedEvent();
    assertThat(event.result()).isEqualTo(LoginAuditResult.SERVER_ERROR);
    assertThat(event.status()).isEqualTo(500);
  }

  @Test
  void ignoresRequestsOtherThanLogin() throws ServletException, IOException {
    LoginAttemptAuditFilter filter = filter(true);
    MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/register");
    request.setServletPath("/auth/register");

    filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

    verify(auditLogger, never()).log(org.mockito.ArgumentMatchers.any());
    verify(clientIpResolver, never()).resolve(request);
  }

  @Test
  void doesNotLogSensitiveLoginRequestContent(CapturedOutput output)
      throws ServletException, IOException {
    LoginAttemptAuditFilter filter =
        new LoginAttemptAuditFilter(
            new LoginAuditLogger(), new LoginAuditProperties(true, false), clientIpResolver);
    MockHttpServletRequest request = loginRequest();
    request.setContentType("application/json");
    request.setContent(
        "{\"email\":\"sensitive@example.com\",\"password\":\"secret-password\","
            .concat("\"captchaToken\":\"secret-captcha\"}")
            .getBytes(StandardCharsets.UTF_8));

    filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

    assertThat(output)
        .contains("securityEvent=LOGIN_ATTEMPT")
        .doesNotContain("sensitive@example.com", "secret-password", "secret-captcha");
  }

  private LoginAttemptAuditFilter filter(boolean includeClientIp) {
    return new LoginAttemptAuditFilter(
        auditLogger, new LoginAuditProperties(true, includeClientIp), clientIpResolver);
  }

  private MockHttpServletRequest loginRequest() {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
    request.setServletPath("/auth/login");
    return request;
  }

  private LoginAuditEvent capturedEvent() {
    ArgumentCaptor<LoginAuditEvent> captor = ArgumentCaptor.forClass(LoginAuditEvent.class);
    verify(auditLogger).log(captor.capture());
    return captor.getValue();
  }
}
