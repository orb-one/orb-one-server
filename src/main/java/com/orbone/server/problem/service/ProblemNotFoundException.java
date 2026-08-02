package com.orbone.server.problem.service;

/**
 * 요청에 담긴 problemId로 problem 테이블을 조회했는데 존재하지 않을 때 던지는 예외.
 * GlobalExceptionHandler에서 잡아 ErrorCode.PROBLEM_NOT_FOUND(404)로 응답한다.
 */
public class ProblemNotFoundException extends RuntimeException {

  public ProblemNotFoundException(String message) {
    super(message);
  }
}
