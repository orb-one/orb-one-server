package com.orbone.server.common.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class AbuseAuditLogger {

  private static final Logger log = LoggerFactory.getLogger(AbuseAuditLogger.class);

  public void log(AbuseAuditEvent event) {
    log.info(
        "securityEvent={} scope={} status={} requestId={} durationMs={}",
        event.type(),
        event.scope(),
        event.status(),
        event.requestId(),
        event.durationMs());
  }
}
