package com.orbone.server.group.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
class GroupAuditFilterTests {

  private static final String GROUP_ID = "550e8400-e29b-41d4-a716-446655440000";
  private static final String MEMBER_ID = "63d96193-78c4-4cd0-a6db-ed5c7e7a2d40";

  private final GroupAuditLogger auditLogger = mock(GroupAuditLogger.class);

  @AfterEach
  void clearRequestId() {
    RequestIdContext.clear();
  }

  @Test
  void recordsGroupMutationsAndTheirOutcomes() throws ServletException, IOException {
    assertEvent("POST", "/groups", 201, GroupAuditAction.GROUP_CREATE);
    assertEvent("PATCH", "/groups/" + GROUP_ID, 403, GroupAuditAction.GROUP_NAME_CHANGE);
    assertEvent("POST", "/groups/" + GROUP_ID + "/members", 201, GroupAuditAction.GROUP_JOIN);
    assertEvent("DELETE", "/groups/" + GROUP_ID + "/members/me", 200, GroupAuditAction.GROUP_LEAVE);
    assertEvent(
        "DELETE",
        "/groups/" + GROUP_ID + "/members/" + MEMBER_ID,
        204,
        GroupAuditAction.GROUP_MEMBER_REMOVE);
    assertEvent("DELETE", "/groups/" + GROUP_ID, 409, GroupAuditAction.GROUP_CLOSE);
    assertEvent(
        "PATCH", "/groups/" + GROUP_ID + "/owner", 200, GroupAuditAction.GROUP_OWNERSHIP_TRANSFER);
  }

  @Test
  void recordsDeniedGroupHomeButNotSuccessfulRead() throws ServletException, IOException {
    assertEvent("GET", "/groups/" + GROUP_ID, 403, GroupAuditAction.GROUP_HOME_ACCESS);
    GroupAuditFilter filter = new GroupAuditFilter(auditLogger);
    filter.doFilter(
        request("GET", "/groups/" + GROUP_ID),
        new MockHttpServletResponse(),
        new MockFilterChain());
    verify(auditLogger, never()).log(any());
  }

  @Test
  void ignoresUnlistedRoutesAndReadOnlyGroupList() throws ServletException, IOException {
    GroupAuditFilter filter = new GroupAuditFilter(auditLogger);
    filter.doFilter(
        request("GET", "/groups"), new MockHttpServletResponse(), new MockFilterChain());
    filter.doFilter(
        request("PATCH", "/groups/" + GROUP_ID + "/problem-sets/123"),
        new MockHttpServletResponse(),
        new MockFilterChain());
    filter.doFilter(
        request("POST", "/auth/login"), new MockHttpServletResponse(), new MockFilterChain());
    verify(auditLogger, never()).log(any());
  }

  @Test
  void treatsEscapedExceptionAsServerError() {
    GroupAuditFilter filter = new GroupAuditFilter(auditLogger);
    assertThatThrownBy(
            () ->
                filter.doFilter(
                    request("DELETE", "/groups/" + GROUP_ID),
                    new MockHttpServletResponse(),
                    (servletRequest, servletResponse) -> {
                      throw new ServletException("test failure");
                    }))
        .isInstanceOf(ServletException.class);

    ArgumentCaptor<GroupAuditEvent> captor = ArgumentCaptor.forClass(GroupAuditEvent.class);
    verify(auditLogger).log(captor.capture());
    assertThat(captor.getValue().result()).isEqualTo(GroupAuditResult.SERVER_ERROR);
    assertThat(captor.getValue().status()).isEqualTo(500);
  }

  @Test
  void doesNotLogUserInputOrResourceIds(CapturedOutput output)
      throws ServletException, IOException {
    GroupAuditFilter filter = new GroupAuditFilter(new GroupAuditLogger());
    MockHttpServletRequest request = request("PATCH", "/groups/" + GROUP_ID + "/owner");
    request.addHeader("Cookie", "access_token=secret-cookie");
    request.setContentType("application/json");
    request.setContent(("{\"newOwnerId\":\"" + MEMBER_ID + "\"}").getBytes(StandardCharsets.UTF_8));

    filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

    assertThat(output)
        .contains("securityEvent=GROUP_OWNERSHIP_TRANSFER")
        .doesNotContain(GROUP_ID, MEMBER_ID, "secret-cookie");
  }

  private void assertEvent(String method, String path, int status, GroupAuditAction action)
      throws ServletException, IOException {
    GroupAuditLogger logger = mock(GroupAuditLogger.class);
    GroupAuditFilter filter = new GroupAuditFilter(logger);
    RequestIdContext.set("request-id");
    filter.doFilter(
        request(method, path),
        new MockHttpServletResponse(),
        (servletRequest, servletResponse) ->
            ((MockHttpServletResponse) servletResponse).setStatus(status));

    ArgumentCaptor<GroupAuditEvent> captor = ArgumentCaptor.forClass(GroupAuditEvent.class);
    verify(logger).log(captor.capture());
    GroupAuditEvent event = captor.getValue();
    assertThat(event.action()).isEqualTo(action);
    assertThat(event.result()).isEqualTo(GroupAuditResult.fromStatus(status));
    assertThat(event.status()).isEqualTo(status);
    assertThat(event.requestId()).isEqualTo("request-id");
    assertThat(event.durationMs()).isNotNegative();
  }

  private MockHttpServletRequest request(String method, String path) {
    MockHttpServletRequest request = new MockHttpServletRequest(method, path);
    request.setServletPath(path);
    return request;
  }
}
