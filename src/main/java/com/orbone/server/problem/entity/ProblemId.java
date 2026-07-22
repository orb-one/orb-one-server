package com.orbone.server.problem.entity;

import com.orbone.server.problem.ProblemProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class ProblemId implements Serializable {

  @Enumerated(EnumType.STRING)
  @Column(name = "provider", nullable = false, length = 32)
  private ProblemProvider provider;

  @Column(name = "problem_id", nullable = false, length = 128)
  private String problemId;

  protected ProblemId() {}

  public ProblemId(ProblemProvider provider, String problemId) {
    this.provider = provider;
    this.problemId = problemId;
  }

  public ProblemProvider getProvider() {
    return provider;
  }

  public String getProblemId() {
    return problemId;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof ProblemId that)) {
      return false;
    }
    return provider == that.provider && Objects.equals(problemId, that.problemId);
  }

  @Override
  public int hashCode() {
    return Objects.hash(provider, problemId);
  }
}
