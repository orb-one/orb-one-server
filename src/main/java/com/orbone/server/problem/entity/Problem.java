package com.orbone.server.problem.entity;

import com.orbone.server.problem.ProblemProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "problem")
public class Problem {

  @Id
  @Column(name = "problem_id", columnDefinition = "CHAR(36)")
  private UUID id;

  @Enumerated(EnumType.STRING)
  @Column(name = "provider", nullable = false, length = 32)
  private ProblemProvider provider;

  @Column(name = "external_problem_id", nullable = false, length = 128)
  private String externalProblemId;

  @Column(name = "name", nullable = false, length = 100)
  private String name;

  @Column(name = "url", length = 500)
  private String url;

  @Column(name = "difficulty", length = 32)
  private String difficulty;

  @CreationTimestamp
  @Column(name = "created_at", updatable = false)
  private LocalDateTime createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at")
  private LocalDateTime updatedAt;

  protected Problem() {}

  public Problem(
      UUID id, ProblemProvider provider, String externalProblemId, String name, String url) {
    this(id, provider, externalProblemId, name, url, null);
  }

  public Problem(
      UUID id,
      ProblemProvider provider,
      String externalProblemId,
      String name,
      String url,
      String difficulty) {
    this.id = id;
    this.provider = provider;
    this.externalProblemId = externalProblemId;
    this.name = name;
    this.url = url;
    this.difficulty = difficulty;
  }

  public void updateDetails(String name, String url) {
    this.name = name;
    this.url = url;
  }

  public void updateDetails(
      ProblemProvider provider,
      String externalProblemId,
      String name,
      String url,
      String difficulty) {
    this.provider = provider;
    this.externalProblemId = externalProblemId;
    this.name = name;
    this.url = url;
    this.difficulty = difficulty;
  }

  public UUID getId() {
    return id;
  }

  public ProblemProvider getProvider() {
    return provider;
  }

  public String getExternalProblemId() {
    return externalProblemId;
  }

  public String getName() {
    return name;
  }

  public String getUrl() {
    return url;
  }

  public String getDifficulty() {
    return difficulty;
  }
}
