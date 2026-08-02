package com.orbone.server.solution.service;

/**
 * 존재하지 않는 solutionId로 조회하거나, 다른 사람의 임시 저장(is_draft=true) 풀이를
 * 조회하려고 할 때 던지는 예외. 후자의 경우도 "존재하지 않는 것처럼" 404로 응답해서
 * 임시 저장 풀이의 존재 자체를 노출하지 않는다.
 * SolutionExceptionHandler에서 잡아 ErrorCode.SOLUTION_NOT_FOUND(404)로 응답한다.
 */
public class SolutionNotFoundException extends RuntimeException {

  public SolutionNotFoundException(String message) {
    super(message);
  }
}
