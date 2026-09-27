package com.orbone.server.auth.audit;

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
@ConditionalOnProperty(prefix = "app.auth.audit.events", name = "enabled", havingValue = "true")
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class AccountAuditFilter extends OncePerRequestFilter {

  private final AccountAuditLogger auditLogger;

  public AccountAuditFilter(AccountAuditLogger auditLogger) {
    this.auditLogger = auditLogger;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return AccountAuditAction.from(request) == null;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    AccountAuditAction action = AccountAuditAction.from(request);
    long startedAt = System.nanoTime();
    boolean completed = false;
    try {
      filterChain.doFilter(request, response);
      completed = true;
    } finally {
      int status = completed ? response.getStatus() : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
      auditLogger.log(
          new AccountAuditEvent(
              action,
              AccountAuditResult.fromStatus(status),
              status,
              RequestIdContext.getOrCreate(),
              TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt),
              action == AccountAuditAction.REFRESH
                  ? RefreshFailureAuditMarker.get(request)
                  : null));
    }
  }
}
