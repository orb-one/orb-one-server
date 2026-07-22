package com.orbone.server.practice.service;

/**
 * 존재하지 않는 연습을 조회/수정/문제등록 하려고 할 때, 또는 연습이 요청 경로의
 * groupId와 다른 그룹에 속해있을 때 던지는 예외.
 * PracticeExceptionHandler에서 잡아 ErrorCode.PRACTICE_NOT_FOUND(404)로 응답한다.
 */
public class PracticeNotFoundException extends RuntimeException {

  public PracticeNotFoundException(String message) {
    super(message);
  }
}
