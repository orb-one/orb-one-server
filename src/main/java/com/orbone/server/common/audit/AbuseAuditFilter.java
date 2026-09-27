package com.orbone.server.common.audit;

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
@ConditionalOnProperty(prefix = "app.audit.abuse", name = "enabled", havingValue = "true")
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class AbuseAuditFilter extends OncePerRequestFilter {

  private final AbuseAuditLogger auditLogger;

  public AbuseAuditFilter(AbuseAuditLogger auditLogger) {
    this.auditLogger = auditLogger;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    long startedAt = System.nanoTime();
    try {
      filterChain.doFilter(request, response);
    } finally {
      AbuseAuditType type = AbuseAuditMarker.get(request);
      if (type != null) {
        auditLogger.log(
            new AbuseAuditEvent(
                type,
                AbuseAuditScope.from(request),
                response.getStatus(),
                RequestIdContext.getOrCreate(),
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt)));
      }
    }
  }
}
