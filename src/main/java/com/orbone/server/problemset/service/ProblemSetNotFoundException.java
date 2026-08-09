package com.orbone.server.problemset.service;

/**
 * 존재하지 않는 문제집을 조회/수정/문제추가 하려고 할 때, 또는 문제집이 요청 경로의
 * groupId와 다른 그룹에 속해있을 때 던지는 예외.
 * ProblemSetExceptionHandler에서 잡아 ErrorCode.PROBLEM_SET_NOT_FOUND(404)로 응답한다.
 */
public class ProblemSetNotFoundException extends RuntimeException {

  public ProblemSetNotFoundException(String message) {
    super(message);
  }
}
