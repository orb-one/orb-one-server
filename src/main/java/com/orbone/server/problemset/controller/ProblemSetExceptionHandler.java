package com.orbone.server.problemset.controller;

import com.orbone.server.common.error.ErrorCode;
import com.orbone.server.common.error.ErrorResponse;
import com.orbone.server.problemset.service.InsufficientProblemCandidatesException;
import com.orbone.server.problemset.service.ProblemAlreadyInSetException;
import com.orbone.server.problemset.service.ProblemNotInSetException;
import com.orbone.server.problemset.service.ProblemSetForbiddenException;
import com.orbone.server.problemset.service.ProblemSetNotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 문제집(ProblemSet) 도메인 전용 예외 핸들러.
 * AuthExceptionHandler와 동일한 패턴: 도메인별 예외를 잡아서 정해진 ErrorCode로 응답한다.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class ProblemSetExceptionHandler {

  @ExceptionHandler(ProblemSetNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleProblemSetNotFound() {
    return errorResponse(ErrorCode.PROBLEM_SET_NOT_FOUND);
  }

  @ExceptionHandler(ProblemSetForbiddenException.class)
  public ResponseEntity<ErrorResponse> handleProblemSetForbidden() {
    return errorResponse(ErrorCode.PROBLEM_SET_FORBIDDEN);
  }

  @ExceptionHandler(ProblemAlreadyInSetException.class)
  public ResponseEntity<ErrorResponse> handleProblemAlreadyInSet() {
    return errorResponse(ErrorCode.PROBLEM_ALREADY_IN_SET);
  }

  @ExceptionHandler(ProblemNotInSetException.class)
  public ResponseEntity<ErrorResponse> handleProblemNotInSet() {
    return errorResponse(ErrorCode.PROBLEM_NOT_IN_SET);
  }

  @ExceptionHandler(InsufficientProblemCandidatesException.class)
  public ResponseEntity<ErrorResponse> handleInsufficientProblemCandidates() {
    return errorResponse(ErrorCode.INSUFFICIENT_PROBLEM_CANDIDATES);
  }

  private ResponseEntity<ErrorResponse> errorResponse(ErrorCode errorCode) {
    return ResponseEntity.status(errorCode.status()).body(ErrorResponse.from(errorCode));
  }
}
