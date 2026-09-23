package com.orbone.server.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.orbone.server.auth.service.InvalidRefreshTokenException;
import com.orbone.server.auth.service.RefreshFailureReason;
import com.orbone.server.common.error.ErrorCode;
import com.orbone.server.common.error.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

class AuthExceptionHandlerTests {

  private final AuthExceptionHandler authExceptionHandler = new AuthExceptionHandler();

  @Test
  void handleDuplicateEmailReturnsConflictResponse() {
    ResponseEntity<ErrorResponse> response = authExceptionHandler.handleDuplicateEmail();

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo(ErrorCode.DUPLICATE_EMAIL);
    assertThat(response.getBody().message()).isEqualTo(ErrorCode.DUPLICATE_EMAIL.message());
    assertThat(response.getBody().timestamp()).isNotNull();
  }

  @Test
  void handleInvalidLoginReturnsUnauthorizedResponse() {
    ResponseEntity<ErrorResponse> response = authExceptionHandler.handleInvalidLogin();

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    assertThat(response.getBody().message()).isEqualTo(ErrorCode.INVALID_CREDENTIALS.message());
    assertThat(response.getBody().timestamp()).isNotNull();
  }

  @Test
  void handleInvalidRefreshTokenReturnsUnauthorizedResponse() {
    ResponseEntity<ErrorResponse> response =
        authExceptionHandler.handleInvalidRefreshToken(
            new InvalidRefreshTokenException(RefreshFailureReason.REUSED),
            new MockHttpServletRequest());

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN);
    assertThat(response.getBody().message()).isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN.message());
    assertThat(response.getBody().timestamp()).isNotNull();
  }

  @Test
  void handleActiveUserNotFoundReturnsUnauthorizedResponse() {
    ResponseEntity<ErrorResponse> response = authExceptionHandler.handleActiveUserNotFound();

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo(ErrorCode.UNAUTHENTICATED);
    assertThat(response.getBody().message()).isEqualTo(ErrorCode.UNAUTHENTICATED.message());
    assertThat(response.getBody().timestamp()).isNotNull();
  }

  @Test
  void handleUserOwnsGroupReturnsConflictResponse() {
    ResponseEntity<ErrorResponse> response = authExceptionHandler.handleUserOwnsGroup();

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo(ErrorCode.USER_OWNS_GROUP);
    assertThat(response.getBody().message()).isEqualTo(ErrorCode.USER_OWNS_GROUP.message());
  }
}
