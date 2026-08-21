package com.orbone.server.problemset.service;

/** 요청한 문제가 해당 문제집에 포함되어 있지 않을 때 발생한다. */
public class ProblemNotInSetException extends RuntimeException {

  public ProblemNotInSetException(String message) {
    super(message);
  }
}
