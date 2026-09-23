package com.orbone.server.auth.audit;

import com.orbone.server.auth.service.RefreshFailureReason;
import jakarta.servlet.http.HttpServletRequest;

public final class RefreshFailureAuditMarker {

  private static final String ATTRIBUTE = RefreshFailureAuditMarker.class.getName() + ".reason";

  private RefreshFailureAuditMarker() {}

  public static void mark(HttpServletRequest request, RefreshFailureReason reason) {
    request.setAttribute(ATTRIBUTE, reason);
  }

  static RefreshFailureReason get(HttpServletRequest request) {
    Object value = request.getAttribute(ATTRIBUTE);
    return value instanceof RefreshFailureReason reason ? reason : null;
  }
}
