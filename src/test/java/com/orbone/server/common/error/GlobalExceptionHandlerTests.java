package com.orbone.server.common.error;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

class GlobalExceptionHandlerTests {

  private final GlobalExceptionHandler globalExceptionHandler = new GlobalExceptionHandler();

  @AfterEach
  void clearRequestId() {
    RequestIdContext.clear();
  }

  @Test
  void duplicateProblemInRequestReturnsBadRequestCode() {
    ResponseEntity<ErrorResponse> response =
        globalExceptionHandler.handleDuplicateProblemInRequest();

    assertThat(response.getStatusCode()).isEqualTo(ErrorCode.DUPLICATE_PROBLEM_IN_REQUEST.status());
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo(ErrorCode.DUPLICATE_PROBLEM_IN_REQUEST);
    assertThat(response.getBody().message())
        .isEqualTo(ErrorCode.DUPLICATE_PROBLEM_IN_REQUEST.message());
    assertThat(response.getBody().requestId()).isNotBlank();
  }
}
