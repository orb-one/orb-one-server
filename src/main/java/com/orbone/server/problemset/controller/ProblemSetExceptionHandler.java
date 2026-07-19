package com.orbone.server.problemset.controller;

import com.orbone.server.common.error.ErrorCode;
import com.orbone.server.problemset.dto.ProblemSetErrorResponse;
import com.orbone.server.problemset.service.ProblemAlreadyInSetException;
import com.orbone.server.problemset.service.ProblemSetForbiddenException;
import com.orbone.server.problemset.service.ProblemSetNotFoundException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 문제집(ProblemSet) 도메인 전용 예외 핸들러.
 * AuthExceptionHandler와 동일한 패턴: 도메인별 예외를 잡아서 정해진 ErrorCode로 응답한다.
 */
@RestControllerAdvice
public class ProblemSetExceptionHandler {

  @ExceptionHandler(ProblemSetNotFoundException.class)
  public ResponseEntity<ProblemSetErrorResponse> handleProblemSetNotFound() {
    return errorResponse(ErrorCode.PROBLEM_SET_NOT_FOUND);
  }

  @ExceptionHandler(ProblemSetForbiddenException.class)
  public ResponseEntity<ProblemSetErrorResponse> handleProblemSetForbidden() {
    return errorResponse(ErrorCode.PROBLEM_SET_FORBIDDEN);
  }

  @ExceptionHandler(ProblemAlreadyInSetException.class)
  public ResponseEntity<ProblemSetErrorResponse> handleProblemAlreadyInSet() {
    return errorResponse(ErrorCode.PROBLEM_ALREADY_IN_SET);
  }

  private ResponseEntity<ProblemSetErrorResponse> errorResponse(ErrorCode errorCode) {
    return ResponseEntity.status(errorCode.status()).body(ProblemSetErrorResponse.from(errorCode));
  }
}
