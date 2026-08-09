package com.orbone.server.problem.service;

/** 제공자와 외부 문제 번호가 같은 문제가 이미 존재할 때 발생한다. */
public class DuplicateProblemException extends RuntimeException {

  public DuplicateProblemException(String message) {
    super(message);
  }
}
