package com.orbone.server.auth.audit;

import static org.assertj.core.api.Assertions.assertThat;

import com.orbone.server.auth.jwt.AccessTokenFailureReason;
import com.orbone.server.common.error.RequestIdContext;
import jakarta.servlet.ServletException;
import java.io.IOException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@ExtendWith(OutputCaptureExtension.class)
class AccessTokenAuditFilterTests {

  @AfterEach
  void clearRequestId() {
    RequestIdContext.clear();
  }

  @Test
  void logsFailureReasonWithoutCookieValue(CapturedOutput output)
      throws ServletException, IOException {
    AccessTokenAuditFilter filter = new AccessTokenAuditFilter(new AccessTokenAuditLogger());
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/users/me");
    request.setServletPath("/users/me");
    request.addHeader("Cookie", "access_token=secret-access-token");
    RequestIdContext.set("request-id");

    filter.doFilter(
        request,
        new MockHttpServletResponse(),
        (servletRequest, servletResponse) -> {
          AccessTokenAuditMarker.mark(request, AccessTokenFailureReason.INVALID_SIGNATURE);
          ((MockHttpServletResponse) servletResponse).setStatus(401);
        });

    assertThat(output)
        .contains(
            "securityEvent=ACCESS_TOKEN_REJECTED",
            "reason=INVALID_SIGNATURE",
            "requestId=request-id")
        .doesNotContain("secret-access-token");
  }
}
