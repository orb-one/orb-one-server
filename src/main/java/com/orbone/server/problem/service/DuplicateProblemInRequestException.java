package com.orbone.server.problem.service;

/** 요청 본문 안에 동일한 제공자와 외부 문제 식별자를 가진 문제가 중복됐을 때 발생한다. */
public class DuplicateProblemInRequestException extends RuntimeException {

  public DuplicateProblemInRequestException(String message) {
    super(message);
  }
}
