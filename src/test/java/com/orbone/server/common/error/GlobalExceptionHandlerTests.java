package com.orbone.server.common.error;

import static org.assertj.core.api.Assertions.assertThat;

import com.orbone.server.common.ratelimit.RateLimitExceededException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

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

  @Test
  void mixedProblemReferenceFormatsReturnInvalidField() {
    ResponseEntity<ErrorResponse> response =
        globalExceptionHandler.handleInvalidProblemReferenceRequest();

    assertThat(response.getStatusCode()).isEqualTo(ErrorCode.INVALID_FIELD.status());
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo(ErrorCode.INVALID_FIELD);
  }

  @Test
  void rateLimitExceededReturnsRetryAfterHeader() {
    ResponseEntity<ErrorResponse> response =
        globalExceptionHandler.handleRateLimitExceeded(
            new RateLimitExceededException(42), new MockHttpServletRequest());

    assertThat(response.getStatusCode()).isEqualTo(ErrorCode.RATE_LIMITED.status());
    assertThat(response.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("42");
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo(ErrorCode.RATE_LIMITED);
  }

  @Test
  void unacceptableResponseTypeReturnsEmptyNotAcceptableResponse() {
    ResponseEntity<Void> response = globalExceptionHandler.handleMediaTypeNotAcceptable();

    assertThat(response.getStatusCode().value()).isEqualTo(406);
    assertThat(response.getBody()).isNull();
  }
}
