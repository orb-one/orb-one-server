package com.orbone.server.practice.service;

/**
 * 연습에 문제를 등록할 때, 요청받은 문제 id 중 이미 그 연습에 등록된 것이 있으면 던지는 예외.
 * (하나라도 중복이면 요청 전체를 거부하는 정책, 문제집과 동일)
 * PracticeExceptionHandler에서 잡아 ErrorCode.PROBLEM_ALREADY_IN_PRACTICE(409)로 응답한다.
 */
public class ProblemAlreadyInPracticeException extends RuntimeException {

  public ProblemAlreadyInPracticeException(String message) {
    super(message);
  }
}
