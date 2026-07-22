package com.orbone.server.practice.controller;

import com.orbone.server.common.error.ErrorCode;
import com.orbone.server.practice.dto.PracticeErrorResponse;
import com.orbone.server.practice.service.PracticeAlreadyEndedException;
import com.orbone.server.practice.service.PracticeForbiddenException;
import com.orbone.server.practice.service.PracticeInvalidEndDateException;
import com.orbone.server.practice.service.PracticeNotFoundException;
import com.orbone.server.practice.service.ProblemAlreadyInPracticeException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 연습(Practice) 도메인 전용 예외 핸들러.
 * AuthExceptionHandler / ProblemSetExceptionHandler와 동일한 패턴.
 */
@RestControllerAdvice
public class PracticeExceptionHandler {

  @ExceptionHandler(PracticeNotFoundException.class)
  public ResponseEntity<PracticeErrorResponse> handlePracticeNotFound() {
    return errorResponse(ErrorCode.PRACTICE_NOT_FOUND);
  }

  @ExceptionHandler(PracticeForbiddenException.class)
  public ResponseEntity<PracticeErrorResponse> handlePracticeForbidden() {
    return errorResponse(ErrorCode.PRACTICE_FORBIDDEN);
  }

  @ExceptionHandler(PracticeAlreadyEndedException.class)
  public ResponseEntity<PracticeErrorResponse> handlePracticeAlreadyEnded() {
    return errorResponse(ErrorCode.PRACTICE_ALREADY_ENDED);
  }

  @ExceptionHandler(PracticeInvalidEndDateException.class)
  public ResponseEntity<PracticeErrorResponse> handlePracticeInvalidEndDate() {
    return errorResponse(ErrorCode.PRACTICE_INVALID_END_DATE);
  }

  @ExceptionHandler(ProblemAlreadyInPracticeException.class)
  public ResponseEntity<PracticeErrorResponse> handleProblemAlreadyInPractice() {
    return errorResponse(ErrorCode.PROBLEM_ALREADY_IN_PRACTICE);
  }

  private ResponseEntity<PracticeErrorResponse> errorResponse(ErrorCode errorCode) {
    return ResponseEntity.status(errorCode.status()).body(PracticeErrorResponse.from(errorCode));
  }
}
