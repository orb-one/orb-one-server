package com.orbone.server.auth.audit;

import com.orbone.server.auth.jwt.AccessTokenFailureReason;
import jakarta.servlet.http.HttpServletRequest;

public final class AccessTokenAuditMarker {

  private static final String ATTRIBUTE = AccessTokenAuditMarker.class.getName() + ".reason";

  private AccessTokenAuditMarker() {}

  public static void mark(HttpServletRequest request, AccessTokenFailureReason reason) {
    request.setAttribute(ATTRIBUTE, reason);
  }

  static AccessTokenFailureReason get(HttpServletRequest request) {
    Object value = request.getAttribute(ATTRIBUTE);
    return value instanceof AccessTokenFailureReason reason ? reason : null;
  }
}
