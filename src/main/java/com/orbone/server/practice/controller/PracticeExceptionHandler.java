package com.orbone.server.practice.controller;

import com.orbone.server.common.error.ErrorCode;
import com.orbone.server.common.error.ErrorResponse;
import com.orbone.server.practice.service.PracticeAlreadyEndedException;
import com.orbone.server.practice.service.PracticeForbiddenException;
import com.orbone.server.practice.service.PracticeInvalidEndDateException;
import com.orbone.server.practice.service.PracticeMinimumProblemRequiredException;
import com.orbone.server.practice.service.PracticeNotFoundException;
import com.orbone.server.practice.service.ProblemAlreadyInPracticeException;
import com.orbone.server.practice.service.ProblemNotInPracticeException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 연습(Practice) 도메인 전용 예외 핸들러.
 * AuthExceptionHandler / ProblemSetExceptionHandler와 동일한 패턴.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class PracticeExceptionHandler {

  @ExceptionHandler(PracticeNotFoundException.class)
  public ResponseEntity<ErrorResponse> handlePracticeNotFound() {
    return errorResponse(ErrorCode.PRACTICE_NOT_FOUND);
  }

  @ExceptionHandler(PracticeForbiddenException.class)
  public ResponseEntity<ErrorResponse> handlePracticeForbidden() {
    return errorResponse(ErrorCode.PRACTICE_FORBIDDEN);
  }

  @ExceptionHandler(PracticeAlreadyEndedException.class)
  public ResponseEntity<ErrorResponse> handlePracticeAlreadyEnded() {
    return errorResponse(ErrorCode.PRACTICE_ALREADY_ENDED);
  }

  @ExceptionHandler(PracticeInvalidEndDateException.class)
  public ResponseEntity<ErrorResponse> handlePracticeInvalidEndDate() {
    return errorResponse(ErrorCode.PRACTICE_INVALID_END_DATE);
  }

  @ExceptionHandler(ProblemAlreadyInPracticeException.class)
  public ResponseEntity<ErrorResponse> handleProblemAlreadyInPractice() {
    return errorResponse(ErrorCode.PROBLEM_ALREADY_IN_PRACTICE);
  }

  @ExceptionHandler(ProblemNotInPracticeException.class)
  public ResponseEntity<ErrorResponse> handleProblemNotInPractice() {
    return errorResponse(ErrorCode.PROBLEM_NOT_IN_PRACTICE);
  }

  @ExceptionHandler(PracticeMinimumProblemRequiredException.class)
  public ResponseEntity<ErrorResponse> handlePracticeMinimumProblemRequired() {
    return errorResponse(ErrorCode.PRACTICE_MINIMUM_PROBLEM_REQUIRED);
  }

  private ResponseEntity<ErrorResponse> errorResponse(ErrorCode errorCode) {
    return ResponseEntity.status(errorCode.status()).body(ErrorResponse.from(errorCode));
  }
}
