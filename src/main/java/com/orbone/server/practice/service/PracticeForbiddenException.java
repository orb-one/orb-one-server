package com.orbone.server.practice.service;

/**
 * 연습을 생성한 사용자가 아닌 다른 사용자가 수정/문제등록을 시도할 때 던지는 예외.
 * PracticeExceptionHandler에서 잡아 ErrorCode.PRACTICE_FORBIDDEN(403)로 응답한다.
 */
public class PracticeForbiddenException extends RuntimeException {

  public PracticeForbiddenException(String message) {
    super(message);
  }
}
