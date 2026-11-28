package com.orbone.server.problemset.service;

public class InsufficientProblemCandidatesException extends RuntimeException {

  public InsufficientProblemCandidatesException(int requestedCount, long availableCount) {
    super("requestedCount=" + requestedCount + ", availableCount=" + availableCount);
  }
}
