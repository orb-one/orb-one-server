package com.orbone.server.solution.service;

/** 공개된 풀이는 다시 임시 저장 상태로 전환할 수 없을 때 발생한다. */
public class SolutionInvalidDraftTransitionException extends RuntimeException {

  public SolutionInvalidDraftTransitionException(String message) {
    super(message);
  }
}
