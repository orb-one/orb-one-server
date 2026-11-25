package com.orbone.server.problem.service;

/** UUID 기반 요청에 지원이 종료된 문제 메타데이터 필드가 들어왔을 때 발생하는 예외. */
public class InvalidProblemReferenceRequestException extends RuntimeException {

  public InvalidProblemReferenceRequestException(String message) {
    super(message);
  }
}
