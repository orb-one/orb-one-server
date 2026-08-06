package com.orbone.server.solution.controller;

import com.orbone.server.common.error.ErrorCode;
import com.orbone.server.common.error.ErrorResponse;
import com.orbone.server.solution.service.SolutionForbiddenException;
import com.orbone.server.solution.service.SolutionNotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 풀이(Solution) 도메인 전용 예외 핸들러.
 * ProblemSetExceptionHandler / PracticeExceptionHandler와 동일한 패턴.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class SolutionExceptionHandler {

  @ExceptionHandler(SolutionNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleSolutionNotFound() {
    return errorResponse(ErrorCode.SOLUTION_NOT_FOUND);
  }

  @ExceptionHandler(SolutionForbiddenException.class)
  public ResponseEntity<ErrorResponse> handleSolutionForbidden() {
    return errorResponse(ErrorCode.FORBIDDEN);
  }

  private ResponseEntity<ErrorResponse> errorResponse(ErrorCode errorCode) {
    return ResponseEntity.status(errorCode.status()).body(ErrorResponse.from(errorCode));
  }
}
