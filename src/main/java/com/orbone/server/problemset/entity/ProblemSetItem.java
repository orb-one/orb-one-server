package com.orbone.server.problemset.entity;

import com.orbone.server.problem.ProblemProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * 문제집/연습(problem_set)과 개별 문제(problem)를 잇는 매핑 엔티티.
 * 컬럼정의서 기준 {@code problem_set_item} 테이블과 매핑된다.
 *
 * 컬럼: id / problem_set_id / provider / problem_id / created_at / updated_at
 * (problem_set_id, provider, problem_id) 조합은 유일해야 한다.
 */
@Entity
@Table(
    name = "problem_set_item",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uk_problem_set_item_set_provider_problem",
            columnNames = {"problem_set_id", "provider", "problem_id"}))
public class ProblemSetItem {

  @Id
  @Column(name = "id", columnDefinition = "CHAR(36)")
  private UUID id;

  @Column(name = "problem_set_id", nullable = false, columnDefinition = "CHAR(36)")
  private UUID problemSetId;

  @Enumerated(EnumType.STRING)
  @Column(name = "provider", nullable = false, length = 32)
  private ProblemProvider provider;

  @Column(name = "problem_id", nullable = false, length = 128)
  private String problemId;

  @CreationTimestamp
  @Column(name = "created_at", updatable = false)
  private LocalDateTime createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at")
  private LocalDateTime updatedAt;

  protected ProblemSetItem() {
    // JPA 기본 생성자
  }

  public ProblemSetItem(UUID problemSetId, ProblemProvider provider, String problemId) {
    this.problemSetId = problemSetId;
    this.provider = provider;
    this.problemId = problemId;
  }

  @PrePersist
  private void assignIdIfAbsent() {
    if (this.id == null) {
      this.id = UUID.randomUUID();
    }
  }

  public UUID getId() {
    return id;
  }

  public UUID getProblemSetId() {
    return problemSetId;
  }

  public ProblemProvider getProvider() {
    return provider;
  }

  public String getProblemId() {
    return problemId;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }
}
