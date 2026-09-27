package com.orbone.server.group.audit;

import jakarta.servlet.http.HttpServletRequest;

public enum GroupAuditAction {
  GROUP_CREATE,
  GROUP_NAME_CHANGE,
  GROUP_HOME_ACCESS,
  GROUP_JOIN,
  GROUP_LEAVE,
  GROUP_MEMBER_REMOVE,
  GROUP_CLOSE,
  GROUP_OWNERSHIP_TRANSFER;

  static GroupAuditAction from(HttpServletRequest request) {
    String method = request.getMethod();
    String[] parts = request.getServletPath().split("/");
    if (parts.length < 2 || !"groups".equals(parts[1])) {
      return null;
    }
    if (parts.length == 2) {
      return "POST".equalsIgnoreCase(method) ? GROUP_CREATE : null;
    }
    if (parts[2].isEmpty()) {
      return null;
    }
    if (parts.length == 3) {
      if ("GET".equalsIgnoreCase(method)) {
        return GROUP_HOME_ACCESS;
      }
      if ("PATCH".equalsIgnoreCase(method)) {
        return GROUP_NAME_CHANGE;
      }
      return "DELETE".equalsIgnoreCase(method) ? GROUP_CLOSE : null;
    }
    if (parts.length == 4) {
      if ("owner".equals(parts[3]) && "PATCH".equalsIgnoreCase(method)) {
        return GROUP_OWNERSHIP_TRANSFER;
      }
      return "members".equals(parts[3]) && "POST".equalsIgnoreCase(method) ? GROUP_JOIN : null;
    }
    if (parts.length == 5 && "members".equals(parts[3])) {
      if (!"DELETE".equalsIgnoreCase(method)) {
        return null;
      }
      return "me".equals(parts[4]) ? GROUP_LEAVE : GROUP_MEMBER_REMOVE;
    }
    return null;
  }
}
