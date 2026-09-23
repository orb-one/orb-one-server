package com.orbone.server.auth.service;

public class InvalidRefreshTokenException extends RuntimeException {

  private final RefreshFailureReason reason;

  public InvalidRefreshTokenException() {
    this(RefreshFailureReason.UNKNOWN);
  }

  public InvalidRefreshTokenException(RefreshFailureReason reason) {
    this.reason = reason;
  }

  public RefreshFailureReason reason() {
    return reason;
  }
}
