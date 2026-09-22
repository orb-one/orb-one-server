package com.orbone.server.common.audit;

import jakarta.servlet.http.HttpServletRequest;

public final class AbuseAuditMarker {

  private static final String ATTRIBUTE = AbuseAuditMarker.class.getName() + ".type";

  private AbuseAuditMarker() {}

  public static void mark(HttpServletRequest request, AbuseAuditType type) {
    request.setAttribute(ATTRIBUTE, type);
  }

  static AbuseAuditType get(HttpServletRequest request) {
    Object value = request.getAttribute(ATTRIBUTE);
    return value instanceof AbuseAuditType type ? type : null;
  }
}
