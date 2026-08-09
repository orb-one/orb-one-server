package com.orbone.server.problemset.service;

/**
 * 문제집을 생성한 사용자가 아닌 다른 사용자가 수정/문제추가를 시도할 때 던지는 예외.
 * ProblemSetExceptionHandler에서 잡아 ErrorCode.PROBLEM_SET_FORBIDDEN(403)로 응답한다.
 */
public class ProblemSetForbiddenException extends RuntimeException {

  public ProblemSetForbiddenException(String message) {
    super(message);
  }
}
