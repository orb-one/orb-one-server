package com.orbone.server.auth.audit;

public enum AccountAuditResult {
  SUCCESS,
  REJECTED_AUTHENTICATION,
  REJECTED_AUTHORIZATION,
  REJECTED_RATE_LIMIT,
  REJECTED_REQUEST,
  SERVER_ERROR;

  static AccountAuditResult fromStatus(int status) {
    if (status >= 200 && status < 300) {
      return SUCCESS;
    }
    return switch (status) {
      case 401 -> REJECTED_AUTHENTICATION;
      case 403 -> REJECTED_AUTHORIZATION;
      case 429 -> REJECTED_RATE_LIMIT;
      default -> status >= 500 ? SERVER_ERROR : REJECTED_REQUEST;
    };
  }
}
