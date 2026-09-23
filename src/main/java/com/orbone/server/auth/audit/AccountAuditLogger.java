package com.orbone.server.auth.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class AccountAuditLogger {

  private static final Logger log = LoggerFactory.getLogger(AccountAuditLogger.class);

  public void log(AccountAuditEvent event) {
    if (event.refreshFailureReason() != null) {
      log.info(
          "securityEvent={} result={} status={} requestId={} durationMs={} reason={}",
          event.action(),
          event.result(),
          event.status(),
          event.requestId(),
          event.durationMs(),
          event.refreshFailureReason());
      return;
    }
    log.info(
        "securityEvent={} result={} status={} requestId={} durationMs={}",
        event.action(),
        event.result(),
        event.status(),
        event.requestId(),
        event.durationMs());
  }
}
