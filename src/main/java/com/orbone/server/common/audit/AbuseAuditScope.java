package com.orbone.server.common.audit;

import jakarta.servlet.http.HttpServletRequest;

public enum AbuseAuditScope {
  LOGIN,
  REGISTER,
  REFRESH,
  ACCOUNT,
  GROUP,
  SOLUTION,
  OTHER;

  static AbuseAuditScope from(HttpServletRequest request) {
    String path = request.getRequestURI();
    String contextPath = request.getContextPath();
    if (!contextPath.isEmpty() && path.startsWith(contextPath)) {
      path = path.substring(contextPath.length());
    }
    if ("/auth/login".equals(path)) {
      return LOGIN;
    }
    if ("/auth/register".equals(path)) {
      return REGISTER;
    }
    if ("/auth/refresh".equals(path)) {
      return REFRESH;
    }
    if ("/users/me".equals(path) || path.startsWith("/users/me/")) {
      return ACCOUNT;
    }
    if ("/groups".equals(path) || path.startsWith("/groups/")) {
      return GROUP;
    }
    if ("/solutions".equals(path) || path.startsWith("/solutions/")) {
      return SOLUTION;
    }
    return OTHER;
  }
}
