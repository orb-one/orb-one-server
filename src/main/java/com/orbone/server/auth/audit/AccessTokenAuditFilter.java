package com.orbone.server.auth.audit;

import com.orbone.server.auth.jwt.AccessTokenFailureReason;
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
public class AccessTokenAuditFilter extends OncePerRequestFilter {

  private final AccessTokenAuditLogger auditLogger;

  public AccessTokenAuditFilter(AccessTokenAuditLogger auditLogger) {
    this.auditLogger = auditLogger;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    long startedAt = System.nanoTime();
    boolean completed = false;
    try {
      filterChain.doFilter(request, response);
      completed = true;
    } finally {
      AccessTokenFailureReason reason = AccessTokenAuditMarker.get(request);
      if (reason != null) {
        int status =
            completed ? response.getStatus() : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
        auditLogger.log(
            new AccessTokenAuditEvent(
                reason,
                status,
                RequestIdContext.getOrCreate(),
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt)));
      }
    }
  }
}
