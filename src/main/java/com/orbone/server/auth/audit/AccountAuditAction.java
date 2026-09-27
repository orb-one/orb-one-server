package com.orbone.server.auth.audit;

import jakarta.servlet.http.HttpServletRequest;

public enum AccountAuditAction {
  REGISTER,
  REFRESH,
  LOGOUT,
  NICKNAME_CHANGE,
  PASSWORD_CHANGE,
  ACCOUNT_DELETE;

  static AccountAuditAction from(HttpServletRequest request) {
    String method = request.getMethod();
    String path = request.getServletPath();
    if ("POST".equalsIgnoreCase(method)) {
      return switch (path) {
        case "/auth/register" -> REGISTER;
        case "/auth/refresh" -> REFRESH;
        case "/auth/logout" -> LOGOUT;
        default -> null;
      };
    }
    if ("PATCH".equalsIgnoreCase(method)) {
      return switch (path) {
        case "/users/me" -> NICKNAME_CHANGE;
        case "/users/me/password" -> PASSWORD_CHANGE;
        default -> null;
      };
    }
    return "DELETE".equalsIgnoreCase(method) && "/users/me".equals(path) ? ACCOUNT_DELETE : null;
  }
}
