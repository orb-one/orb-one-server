package com.orbone.server.solution.service;

/** 다른 사용자의 공개 풀이를 수정하려 할 때 발생한다. */
public class SolutionForbiddenException extends RuntimeException {

  public SolutionForbiddenException(String message) {
    super(message);
  }
}
