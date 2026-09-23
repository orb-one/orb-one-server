package com.orbone.server.auth.jwt;

public enum AccessTokenFailureReason {
  EXPIRED,
  INVALID_SIGNATURE,
  INVALID_CLAIMS,
  MALFORMED,
  UNSUPPORTED,
  UNKNOWN
}
