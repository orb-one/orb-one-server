package com.orbone.server.auth.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class AccessTokenAuditLogger {

  private static final Logger log = LoggerFactory.getLogger(AccessTokenAuditLogger.class);

  public void log(AccessTokenAuditEvent event) {
    log.info(
        "securityEvent=ACCESS_TOKEN_REJECTED reason={} status={} requestId={} durationMs={}",
        event.reason(),
        event.status(),
        event.requestId(),
        event.durationMs());
  }
}
