package com.orbone.server.auth.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoginAuditLogger {

  private static final Logger log = LoggerFactory.getLogger(LoginAuditLogger.class);

  public void log(LoginAuditEvent event) {
    if (event.clientIp() == null) {
      log.info(
          "securityEvent=LOGIN_ATTEMPT result={} status={} requestId={} durationMs={}",
          event.result(),
          event.status(),
          event.requestId(),
          event.durationMs());
      return;
    }

    log.info(
        "securityEvent=LOGIN_ATTEMPT result={} status={} requestId={} clientIp={} durationMs={}",
        event.result(),
        event.status(),
        event.requestId(),
        event.clientIp(),
        event.durationMs());
  }
}
