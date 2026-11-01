package com.orbone.server.practice.service;

/**
 * 이미 종료(현재 시각 >= end_date)된 연습을 수정하거나, 그 연습에 문제를 등록하려고 할 때 던지는 예외.
 * PracticeExceptionHandler에서 잡아 ErrorCode.PRACTICE_ALREADY_ENDED(409)로 응답한다.
 */
public class PracticeAlreadyEndedException extends RuntimeException {

  public PracticeAlreadyEndedException(String message) {
    super(message);
  }
}
