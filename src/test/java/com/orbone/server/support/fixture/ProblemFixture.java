package com.orbone.server.support.fixture;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.entity.Problem;
import java.util.UUID;

/** 테스트에서 사용할 문제 fixture. */
public final class ProblemFixture {

  private ProblemFixture() {}

  public static Problem problem() {
    String externalProblemId = UUID.randomUUID().toString();
    return problem(
        UUID.randomUUID(),
        ProblemProvider.BOJ,
        externalProblemId,
        "테스트 문제",
        "https://example.com/problems/" + externalProblemId);
  }

  public static Problem problem(
      UUID id, ProblemProvider provider, String externalProblemId, String name, String url) {
    return new Problem(id, provider, externalProblemId, name, url);
  }

  public static Problem problem(
      UUID id,
      ProblemProvider provider,
      String externalProblemId,
      String name,
      String url,
      String difficulty) {
    return new Problem(id, provider, externalProblemId, name, url, difficulty);
  }
}
