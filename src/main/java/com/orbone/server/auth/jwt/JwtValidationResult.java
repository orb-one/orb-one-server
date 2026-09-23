package com.orbone.server.auth.jwt;

public record JwtValidationResult(JwtClaims claims, AccessTokenFailureReason failureReason) {

  public static JwtValidationResult valid(JwtClaims claims) {
    return new JwtValidationResult(claims, null);
  }

  public static JwtValidationResult invalid(AccessTokenFailureReason failureReason) {
    return new JwtValidationResult(null, failureReason);
  }

  public boolean isValid() {
    return claims != null;
  }
}
