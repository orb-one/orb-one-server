package com.orbone.server.auth.audit;

import com.orbone.server.common.error.RequestIdContext;
import com.orbone.server.common.ratelimit.ClientIpResolver;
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
@ConditionalOnProperty(prefix = "app.auth.audit.login", name = "enabled", havingValue = "true")
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class LoginAttemptAuditFilter extends OncePerRequestFilter {

  private static final String LOGIN_PATH = "/auth/login";

  private final LoginAuditLogger auditLogger;
  private final LoginAuditProperties properties;
  private final ClientIpResolver clientIpResolver;

  public LoginAttemptAuditFilter(
      LoginAuditLogger auditLogger,
      LoginAuditProperties properties,
      ClientIpResolver clientIpResolver) {
    this.auditLogger = auditLogger;
    this.properties = properties;
    this.clientIpResolver = clientIpResolver;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return !"POST".equalsIgnoreCase(request.getMethod())
        || !LOGIN_PATH.equals(request.getServletPath());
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
      int status = completed ? response.getStatus() : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
      String clientIp = properties.includeClientIp() ? clientIpResolver.resolve(request) : null;
      long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
      auditLogger.log(
          new LoginAuditEvent(
              LoginAuditResult.fromStatus(status),
              status,
              RequestIdContext.getOrCreate(),
              clientIp,
              durationMs));
    }
  }
}
