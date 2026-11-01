package com.orbone.server.problem.service;

/** 서로 다른 문제 참조 형식을 한 요청에서 함께 사용했을 때 발생하는 예외. */
public class InvalidProblemReferenceRequestException extends RuntimeException {

  public InvalidProblemReferenceRequestException(String message) {
    super(message);
  }
}
