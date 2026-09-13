package com.orbone.server.common.ratelimit;

import com.orbone.server.common.ratelimit.RateLimiter.Attempt;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class ApiRateLimitInterceptor implements HandlerInterceptor {

  private static final String ACCOUNT_USER_POLICY = "account-sensitive-user";
  private static final String ACCOUNT_IP_POLICY = "account-sensitive-ip";
  private static final String SOLUTION_CREATE_POLICY = "solution-create";
  private static final String SOLUTION_UPDATE_POLICY = "solution-update";
  private static final String SOLUTION_DELETE_RESTORE_POLICY = "solution-delete-restore";
  private static final String GROUP_STANDARD_POLICY = "group-standard";
  private static final String GROUP_SENSITIVE_POLICY = "group-sensitive";

  private final RateLimiter rateLimiter;
  private final RateLimitProperties properties;
  private final ClientIpResolver clientIpResolver;

  public ApiRateLimitInterceptor(
      RateLimiter rateLimiter, RateLimitProperties properties, ClientIpResolver clientIpResolver) {
    this.rateLimiter = rateLimiter;
    this.properties = properties;
    this.clientIpResolver = clientIpResolver;
  }

  @Override
  public boolean preHandle(
      HttpServletRequest request, HttpServletResponse response, Object handler) {
    String userId = authenticatedUserId();
    if (userId == null) {
      return true;
    }

    List<Attempt> attempts = attempts(request, userId);
    if (!attempts.isEmpty()) {
      rateLimiter.enforce(attempts.toArray(Attempt[]::new));
    }
    return true;
  }

  private List<Attempt> attempts(HttpServletRequest request, String userId) {
    String path = applicationPath(request);
    String method = request.getMethod();

    if (isAccountSensitive(method, path)) {
      return List.of(
          new Attempt(ACCOUNT_USER_POLICY, userId, properties.accountSensitive()),
          new Attempt(
              ACCOUNT_IP_POLICY, clientIpResolver.resolve(request), properties.accountSensitive()));
    }

    List<String> segments = pathSegments(path);
    Attempt solutionAttempt = solutionAttempt(method, segments, userId);
    if (solutionAttempt != null) {
      return List.of(solutionAttempt);
    }

    Attempt groupAttempt = groupAttempt(method, segments, userId);
    return groupAttempt == null ? List.of() : List.of(groupAttempt);
  }

  private boolean isAccountSensitive(String method, String path) {
    return (HttpMethod.PATCH.matches(method) && "/users/me/password".equals(path))
        || (HttpMethod.DELETE.matches(method) && "/users/me".equals(path));
  }

  private Attempt solutionAttempt(String method, List<String> segments, String userId) {
    if (segments.size() == 1
        && "solutions".equals(segments.get(0))
        && HttpMethod.POST.matches(method)) {
      return new Attempt(SOLUTION_CREATE_POLICY, userId, properties.solutionCreate());
    }
    if (segments.size() == 2 && "solutions".equals(segments.get(0))) {
      if (HttpMethod.PUT.matches(method)) {
        return new Attempt(SOLUTION_UPDATE_POLICY, userId, properties.solutionUpdate());
      }
      if (HttpMethod.DELETE.matches(method)) {
        return new Attempt(
            SOLUTION_DELETE_RESTORE_POLICY, userId, properties.solutionDeleteRestore());
      }
    }
    if (segments.size() == 3
        && "solutions".equals(segments.get(0))
        && "restore".equals(segments.get(2))
        && HttpMethod.POST.matches(method)) {
      return new Attempt(
          SOLUTION_DELETE_RESTORE_POLICY, userId, properties.solutionDeleteRestore());
    }
    return null;
  }

  private Attempt groupAttempt(String method, List<String> segments, String userId) {
    if (segments.size() == 1
        && "groups".equals(segments.get(0))
        && HttpMethod.POST.matches(method)) {
      return new Attempt(GROUP_STANDARD_POLICY, userId, properties.groupStandard());
    }
    if (segments.size() < 2 || !"groups".equals(segments.get(0))) {
      return null;
    }

    String groupScopedIdentifier = userId + ':' + segments.get(1);
    if (segments.size() == 2) {
      if (HttpMethod.PATCH.matches(method)) {
        return new Attempt(
            GROUP_STANDARD_POLICY, groupScopedIdentifier, properties.groupStandard());
      }
      if (HttpMethod.DELETE.matches(method)) {
        return new Attempt(
            GROUP_SENSITIVE_POLICY, groupScopedIdentifier, properties.groupSensitive());
      }
    }
    if (segments.size() == 3
        && "members".equals(segments.get(2))
        && HttpMethod.POST.matches(method)) {
      return new Attempt(GROUP_STANDARD_POLICY, groupScopedIdentifier, properties.groupStandard());
    }
    if (segments.size() == 3
        && "owner".equals(segments.get(2))
        && HttpMethod.PATCH.matches(method)) {
      return new Attempt(
          GROUP_SENSITIVE_POLICY, groupScopedIdentifier, properties.groupSensitive());
    }
    if (segments.size() == 4
        && "members".equals(segments.get(2))
        && HttpMethod.DELETE.matches(method)) {
      return new Attempt(GROUP_STANDARD_POLICY, groupScopedIdentifier, properties.groupStandard());
    }
    return null;
  }

  private String applicationPath(HttpServletRequest request) {
    String requestUri = request.getRequestURI();
    String contextPath = request.getContextPath();
    return contextPath.isEmpty() ? requestUri : requestUri.substring(contextPath.length());
  }

  private List<String> pathSegments(String path) {
    List<String> segments = new ArrayList<>();
    for (String segment : path.split("/")) {
      if (!segment.isBlank()) {
        segments.add(segment);
      }
    }
    return segments;
  }

  private String authenticatedUserId() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    Object principal = authentication == null ? null : authentication.getPrincipal();
    return principal instanceof String userId ? userId : null;
  }
}
