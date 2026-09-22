package com.orbone.server.group.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class GroupAuditLogger {

  private static final Logger log = LoggerFactory.getLogger(GroupAuditLogger.class);

  public void log(GroupAuditEvent event) {
    log.info(
        "securityEvent={} result={} status={} requestId={} durationMs={}",
        event.action(),
        event.result(),
        event.status(),
        event.requestId(),
        event.durationMs());
  }
}
