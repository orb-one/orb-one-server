package com.orbone.server.group.audit;

import com.orbone.server.common.error.RequestIdContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@ConditionalOnProperty(prefix = "app.group.audit", name = "enabled", havingValue = "true")
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class GroupAuditFilter extends OncePerRequestFilter {

  private final GroupAuditLogger auditLogger;

  public GroupAuditFilter(GroupAuditLogger auditLogger) {
    this.auditLogger = auditLogger;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return GroupAuditAction.from(request) == null;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    GroupAuditAction action = GroupAuditAction.from(request);
    long startedAt = System.nanoTime();
    boolean completed = false;
    try {
      filterChain.doFilter(request, response);
      completed = true;
    } finally {
      int status = completed ? response.getStatus() : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
      // Successful group-home reads are not security events; only rejected access is recorded.
      if (action != GroupAuditAction.GROUP_HOME_ACCESS || status == 401 || status == 403) {
        auditLogger.log(
            new GroupAuditEvent(
                action,
                GroupAuditResult.fromStatus(status),
                status,
                RequestIdContext.getOrCreate(),
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt)));
      }
    }
  }
}
