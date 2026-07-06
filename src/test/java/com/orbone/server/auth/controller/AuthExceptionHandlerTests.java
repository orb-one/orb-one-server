package com.orbone.server.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.orbone.server.auth.dto.ErrorResponse;
import com.orbone.server.common.error.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class AuthExceptionHandlerTests {

  private final AuthExceptionHandler authExceptionHandler = new AuthExceptionHandler();

  @Test
  void handleDuplicateEmailReturnsConflictResponse() {
    ResponseEntity<ErrorResponse> response = authExceptionHandler.handleDuplicateEmail();

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo(ErrorCode.DUPLICATE_EMAIL);
    assertThat(response.getBody().message()).isEqualTo("이미 가입된 이메일입니다.");
    assertThat(response.getBody().timestamp()).isNotNull();
  }

  @Test
  void handleInvalidLoginReturnsUnauthorizedResponse() {
    ResponseEntity<ErrorResponse> response = authExceptionHandler.handleInvalidLogin();

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    assertThat(response.getBody().message()).isEqualTo("이메일 또는 비밀번호가 올바르지 않습니다.");
    assertThat(response.getBody().timestamp()).isNotNull();
  }

  @Test
  void handleInvalidRefreshTokenReturnsUnauthorizedResponse() {
    ResponseEntity<ErrorResponse> response = authExceptionHandler.handleInvalidRefreshToken();

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN);
    assertThat(response.getBody().message()).isEqualTo("Refresh Token이 유효하지 않습니다.");
    assertThat(response.getBody().timestamp()).isNotNull();
  }
}
