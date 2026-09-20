package com.orbone.server.auth.audit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class LoginAuditLoggerTests {

  private final LoginAuditLogger auditLogger = new LoginAuditLogger();

  @Test
  void omitsClientIpFieldWhenClientIpIsDisabled(CapturedOutput output) {
    auditLogger.log(new LoginAuditEvent(LoginAuditResult.SUCCESS, 200, "request-id", null, 12L));

    assertThat(output)
        .contains(
            "securityEvent=LOGIN_ATTEMPT result=SUCCESS status=200 requestId=request-id"
                + " durationMs=12")
        .doesNotContain("clientIp=");
  }

  @Test
  void includesClientIpFieldWhenClientIpIsEnabled(CapturedOutput output) {
    auditLogger.log(
        new LoginAuditEvent(
            LoginAuditResult.REJECTED_CREDENTIALS, 401, "request-id", "203.0.113.10", 8L));

    assertThat(output)
        .contains(
            "securityEvent=LOGIN_ATTEMPT result=REJECTED_CREDENTIALS status=401"
                + " requestId=request-id clientIp=203.0.113.10 durationMs=8");
  }
}
