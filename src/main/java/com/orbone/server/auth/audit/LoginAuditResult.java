package com.orbone.server.auth.audit;

public enum LoginAuditResult {
  SUCCESS,
  REJECTED_REQUEST,
  REJECTED_CREDENTIALS,
  REJECTED_RATE_LIMIT,
  SERVER_ERROR;

  static LoginAuditResult fromStatus(int status) {
    if (status >= 200 && status < 300) {
      return SUCCESS;
    }
    return switch (status) {
      case 401 -> REJECTED_CREDENTIALS;
      case 429 -> REJECTED_RATE_LIMIT;
      default -> status >= 500 ? SERVER_ERROR : REJECTED_REQUEST;
    };
  }
}
