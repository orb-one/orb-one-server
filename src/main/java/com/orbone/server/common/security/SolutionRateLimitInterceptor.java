package com.orbone.server.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.orbone.server.common.error.ErrorCode;
import com.orbone.server.common.error.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** 풀이 등록·수정 요청을 사용자 ID 기준으로 제한한다. */
@Component
public class SolutionRateLimitInterceptor implements HandlerInterceptor {

  private static final List<Limit> CREATE_LIMITS =
      List.of(
          new Limit(3, Duration.ofMinutes(1)),
          new Limit(20, Duration.ofHours(1)),
          new Limit(100, Duration.ofDays(1)));
  private static final List<Limit> UPDATE_LIMITS =
      List.of(
          new Limit(10, Duration.ofMinutes(1)),
          new Limit(120, Duration.ofHours(1)),
          new Limit(500, Duration.ofDays(1)));

  private final Cache<String, RequestHistory> requestHistories;
  private final ObjectMapper objectMapper;

  @Autowired
  public SolutionRateLimitInterceptor(ObjectMapper objectMapper) {
    this(Caffeine.newBuilder().expireAfterAccess(Duration.ofDays(2)).build(), objectMapper);
  }

  SolutionRateLimitInterceptor(
      Cache<String, RequestHistory> requestHistories, ObjectMapper objectMapper) {
    this.requestHistories = requestHistories;
    this.objectMapper = objectMapper;
  }

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
      throws Exception {
    RequestType requestType = requestType(request);
    if (requestType == null) {
      return true;
    }

    String userId = authenticatedUserId();
    if (userId == null) {
      return true;
    }

    RequestHistory requestHistory =
        requestHistories.get(userId + ':' + requestType.name(), ignored -> new RequestHistory());
    long retryAfterSeconds = requestHistory.recordIfAllowed(requestType.limits(), Instant.now());
    if (retryAfterSeconds == 0) {
      return true;
    }

    writeRateLimitedResponse(response, retryAfterSeconds);
    return false;
  }

  private RequestType requestType(HttpServletRequest request) {
    String requestUri = request.getRequestURI();
    if (HttpMethod.POST.matches(request.getMethod()) && "/solutions".equals(requestUri)) {
      return RequestType.CREATE;
    }
    if (HttpMethod.PUT.matches(request.getMethod()) && requestUri.startsWith("/solutions/")) {
      return RequestType.UPDATE;
    }
    return null;
  }

  private String authenticatedUserId() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    Object principal = authentication == null ? null : authentication.getPrincipal();
    return principal instanceof String userId ? userId : null;
  }

  private void writeRateLimitedResponse(HttpServletResponse response, long retryAfterSeconds)
      throws Exception {
    ErrorCode errorCode = ErrorCode.RATE_LIMITED;
    response.setStatus(errorCode.status().value());
    response.setHeader("Retry-After", Long.toString(retryAfterSeconds));
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    objectMapper.writeValue(response.getWriter(), ErrorResponse.from(errorCode));
  }

  private enum RequestType {
    CREATE(CREATE_LIMITS),
    UPDATE(UPDATE_LIMITS);

    private final List<Limit> limits;

    RequestType(List<Limit> limits) {
      this.limits = limits;
    }

    List<Limit> limits() {
      return limits;
    }
  }

  private record Limit(int maximumRequests, Duration duration) {}

  private static final class RequestHistory {

    private final ArrayDeque<Instant> requests = new ArrayDeque<>();

    synchronized long recordIfAllowed(List<Limit> limits, Instant now) {
      Instant oldestRelevant = now.minus(Duration.ofDays(1));
      while (!requests.isEmpty() && requests.peekFirst().isBefore(oldestRelevant)) {
        requests.removeFirst();
      }

      long retryAfterSeconds = 0;
      for (Limit limit : limits) {
        Instant windowStart = now.minus(limit.duration());
        long requestCount =
            requests.stream().filter(requestedAt -> !requestedAt.isBefore(windowStart)).count();
        if (requestCount >= limit.maximumRequests()) {
          Instant oldestInWindow =
              requests.stream()
                  .filter(requestedAt -> !requestedAt.isBefore(windowStart))
                  .findFirst()
                  .orElseThrow();
          long retryAfterForLimit =
              Math.max(
                  1, Duration.between(now, oldestInWindow.plus(limit.duration())).toSeconds() + 1);
          retryAfterSeconds = Math.max(retryAfterSeconds, retryAfterForLimit);
        }
      }
      if (retryAfterSeconds > 0) {
        return retryAfterSeconds;
      }

      requests.addLast(now);
      return 0;
    }
  }
}
