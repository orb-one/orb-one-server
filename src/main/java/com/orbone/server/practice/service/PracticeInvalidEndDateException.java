package com.orbone.server.practice.service;

/**
 * 연습 생성/수정 시, 요청 기간이 역전됐거나 종료 시각(endDate)이 현재 시각 이후가 아닐 때 던지는 예외.
 * PracticeExceptionHandler에서 잡아 ErrorCode.PRACTICE_INVALID_END_DATE(400)로 응답한다.
 */
public class PracticeInvalidEndDateException extends RuntimeException {

  public PracticeInvalidEndDateException(String message) {
    super(message);
  }
}
