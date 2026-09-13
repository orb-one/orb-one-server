package com.orbone.server.practice.service;

public class ProblemNotInPracticeException extends RuntimeException {

  public ProblemNotInPracticeException(String message) {
    super(message);
  }
}
