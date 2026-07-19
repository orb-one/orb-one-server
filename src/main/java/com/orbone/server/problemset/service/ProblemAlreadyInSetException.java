package com.orbone.server.problemset.service;

/**
 * 문제집에 문제를 추가할 때, 요청받은 문제 id 중 이미 문제집에 포함된 것이 있으면 던지는 예외.
 * (하나라도 중복이면 요청 전체를 거부하는 정책)
 * ProblemSetExceptionHandler에서 잡아 ErrorCode.PROBLEM_ALREADY_IN_SET(409)로 응답한다.
 */
public class ProblemAlreadyInSetException extends RuntimeException {

  public ProblemAlreadyInSetException(String message) {
    super(message);
  }
}
