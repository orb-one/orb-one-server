package com.orbone.server.auth.controller;

import com.orbone.server.auth.audit.RefreshFailureAuditMarker;
import com.orbone.server.auth.captcha.CaptchaInvalidException;
import com.orbone.server.auth.service.DuplicateEmailException;
import com.orbone.server.auth.service.InvalidLoginException;
import com.orbone.server.auth.service.InvalidRefreshTokenException;
import com.orbone.server.common.audit.AbuseAuditMarker;
import com.orbone.server.common.audit.AbuseAuditType;
import com.orbone.server.common.error.ErrorCode;
import com.orbone.server.common.error.ErrorResponse;
import com.orbone.server.common.security.ActiveUserNotFoundException;
import com.orbone.server.user.service.UserOwnsGroupException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class AuthExceptionHandler {

  @ExceptionHandler(DuplicateEmailException.class)
  public ResponseEntity<ErrorResponse> handleDuplicateEmail() {
    return errorResponse(ErrorCode.DUPLICATE_EMAIL);
  }

  @ExceptionHandler(InvalidLoginException.class)
  public ResponseEntity<ErrorResponse> handleInvalidLogin() {
    return errorResponse(ErrorCode.INVALID_CREDENTIALS);
  }

  @ExceptionHandler(InvalidRefreshTokenException.class)
  public ResponseEntity<ErrorResponse> handleInvalidRefreshToken(
      InvalidRefreshTokenException exception, HttpServletRequest request) {
    RefreshFailureAuditMarker.mark(request, exception.reason());
    return errorResponse(ErrorCode.INVALID_REFRESH_TOKEN);
  }

  @ExceptionHandler(CaptchaInvalidException.class)
  public ResponseEntity<ErrorResponse> handleCaptchaInvalid(HttpServletRequest request) {
    AbuseAuditMarker.mark(request, AbuseAuditType.CAPTCHA_REJECTED);
    return errorResponse(ErrorCode.CAPTCHA_INVALID);
  }

  @ExceptionHandler(ActiveUserNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleActiveUserNotFound() {
    return errorResponse(ErrorCode.UNAUTHENTICATED);
  }

  @ExceptionHandler(UserOwnsGroupException.class)
  public ResponseEntity<ErrorResponse> handleUserOwnsGroup() {
    return errorResponse(ErrorCode.USER_OWNS_GROUP);
  }

  private ResponseEntity<ErrorResponse> errorResponse(ErrorCode errorCode) {
    return ResponseEntity.status(errorCode.status()).body(ErrorResponse.from(errorCode));
  }
}
