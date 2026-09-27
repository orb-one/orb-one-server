package com.orbone.server.auth.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.orbone.server.auth.service.RefreshFailureReason;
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
class AccountAuditFilterTests {

  private final AccountAuditLogger auditLogger = mock(AccountAuditLogger.class);

  @AfterEach
  void clearRequestId() {
    RequestIdContext.clear();
  }

  @Test
  void recordsAccountAndTokenRoutesWithOnlyWhitelistedActions()
      throws ServletException, IOException {
    assertEvent("POST", "/auth/register", 201, AccountAuditAction.REGISTER);
    assertEvent("POST", "/auth/refresh", 401, AccountAuditAction.REFRESH);
    assertEvent("POST", "/auth/logout", 200, AccountAuditAction.LOGOUT);
    assertEvent("PATCH", "/users/me", 200, AccountAuditAction.NICKNAME_CHANGE);
    assertEvent("PATCH", "/users/me/password", 429, AccountAuditAction.PASSWORD_CHANGE);
    assertEvent("DELETE", "/users/me", 204, AccountAuditAction.ACCOUNT_DELETE);
  }

  @Test
  void distinguishesAuthorizationAndServerFailures() {
    assertThat(AccountAuditResult.fromStatus(403))
        .isEqualTo(AccountAuditResult.REJECTED_AUTHORIZATION);
    assertThat(AccountAuditResult.fromStatus(409)).isEqualTo(AccountAuditResult.REJECTED_REQUEST);
    assertThat(AccountAuditResult.fromStatus(500)).isEqualTo(AccountAuditResult.SERVER_ERROR);
  }

  @Test
  void recordsRefreshFailureReasonWithoutTokenValue() throws ServletException, IOException {
    AccountAuditFilter filter = new AccountAuditFilter(auditLogger);
    MockHttpServletRequest request = request("POST", "/auth/refresh");
    request.addHeader("Cookie", "refresh_token=secret-value");
    filter.doFilter(
        request,
        new MockHttpServletResponse(),
        (servletRequest, servletResponse) -> {
          RefreshFailureAuditMarker.mark(request, RefreshFailureReason.REUSED);
          ((MockHttpServletResponse) servletResponse).setStatus(401);
        });

    ArgumentCaptor<AccountAuditEvent> captor = ArgumentCaptor.forClass(AccountAuditEvent.class);
    verify(auditLogger).log(captor.capture());
    assertThat(captor.getValue().refreshFailureReason()).isEqualTo(RefreshFailureReason.REUSED);
  }

  @Test
  void logsRefreshFailureReasonButNotCookie(CapturedOutput output)
      throws ServletException, IOException {
    AccountAuditFilter filter = new AccountAuditFilter(new AccountAuditLogger());
    MockHttpServletRequest request = request("POST", "/auth/refresh");
    request.addHeader("Cookie", "refresh_token=secret-refresh-value");

    filter.doFilter(
        request,
        new MockHttpServletResponse(),
        (servletRequest, servletResponse) -> {
          RefreshFailureAuditMarker.mark(request, RefreshFailureReason.REUSED);
          ((MockHttpServletResponse) servletResponse).setStatus(401);
        });

    assertThat(output)
        .contains("securityEvent=REFRESH", "reason=REUSED")
        .doesNotContain("secret-refresh-value");
  }

  @Test
  void usesServerErrorWhenExceptionEscapesTheChain() {
    AccountAuditFilter filter = new AccountAuditFilter(auditLogger);
    MockHttpServletRequest request = request("DELETE", "/users/me");

    assertThatThrownBy(
            () ->
                filter.doFilter(
                    request,
                    new MockHttpServletResponse(),
                    (servletRequest, servletResponse) -> {
                      throw new ServletException("test failure");
                    }))
        .isInstanceOf(ServletException.class);

    ArgumentCaptor<AccountAuditEvent> captor = ArgumentCaptor.forClass(AccountAuditEvent.class);
    verify(auditLogger).log(captor.capture());
    assertThat(captor.getValue().result()).isEqualTo(AccountAuditResult.SERVER_ERROR);
    assertThat(captor.getValue().status()).isEqualTo(500);
  }

  @Test
  void ignoresReadLoginAndUnlistedRoutes() throws ServletException, IOException {
    AccountAuditFilter filter = new AccountAuditFilter(auditLogger);
    filter.doFilter(
        request("GET", "/users/me"), new MockHttpServletResponse(), new MockFilterChain());
    filter.doFilter(
        request("POST", "/auth/login"), new MockHttpServletResponse(), new MockFilterChain());
    filter.doFilter(
        request("POST", "/auth/unknown"), new MockHttpServletResponse(), new MockFilterChain());

    verify(auditLogger, never()).log(any());
  }

  @Test
  void neverEmitsRequestBodyOrCookie(CapturedOutput output) throws ServletException, IOException {
    AccountAuditFilter filter = new AccountAuditFilter(new AccountAuditLogger());
    MockHttpServletRequest request = request("PATCH", "/users/me/password");
    request.addHeader("Cookie", "refresh_token=secret-cookie");
    request.setContentType("application/json");
    request.setContent(
        "{\"currentPassword\":\"secret-old\",\"newPassword\":\"secret-new\"}"
            .getBytes(StandardCharsets.UTF_8));

    filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

    assertThat(output)
        .contains("securityEvent=PASSWORD_CHANGE")
        .doesNotContain("secret-cookie", "secret-old", "secret-new");
  }

  private void assertEvent(String method, String path, int status, AccountAuditAction action)
      throws ServletException, IOException {
    AccountAuditLogger logger = mock(AccountAuditLogger.class);
    AccountAuditFilter filter = new AccountAuditFilter(logger);
    RequestIdContext.set("request-id");
    filter.doFilter(
        request(method, path),
        new MockHttpServletResponse(),
        (servletRequest, servletResponse) ->
            ((MockHttpServletResponse) servletResponse).setStatus(status));

    ArgumentCaptor<AccountAuditEvent> captor = ArgumentCaptor.forClass(AccountAuditEvent.class);
    verify(logger).log(captor.capture());
    AccountAuditEvent event = captor.getValue();
    assertThat(event.action()).isEqualTo(action);
    assertThat(event.result()).isEqualTo(AccountAuditResult.fromStatus(status));
    assertThat(event.status()).isEqualTo(status);
    assertThat(event.requestId()).isEqualTo("request-id");
    assertThat(event.durationMs()).isNotNegative();
    assertThat(event.refreshFailureReason()).isNull();
  }

  private MockHttpServletRequest request(String method, String path) {
    MockHttpServletRequest request = new MockHttpServletRequest(method, path);
    request.setServletPath(path);
    return request;
  }
}
