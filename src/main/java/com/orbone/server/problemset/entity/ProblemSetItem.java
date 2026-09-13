package com.orbone.server.problemset.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * 컬럼: id / problem_set_id / problem_id / created_at / updated_at
 * (problem_set_id, problem_id) 조합은 유일해야 한다.
 */
@Entity
@Table(
    name = "problem_set_item",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uk_problem_set_item_set_problem",
            columnNames = {"problem_set_id", "problem_id"}))
public class ProblemSetItem {

  @Id
  @Column(name = "id", columnDefinition = "CHAR(36)")
  private UUID id;

  @Column(name = "problem_set_id", nullable = false, columnDefinition = "CHAR(36)")
  private UUID problemSetId;

  @Column(name = "problem_id", nullable = false, columnDefinition = "CHAR(36)")
  private UUID problemId;

  @CreationTimestamp
  @Column(name = "created_at", updatable = false)
  private LocalDateTime createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at")
  private LocalDateTime updatedAt;

  protected ProblemSetItem() {
    // JPA 기본 생성자
  }

  public ProblemSetItem(UUID problemSetId, UUID problemId) {
    this.problemSetId = problemSetId;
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

  public UUID getProblemId() {
    return problemId;
  }

  public void replaceProblemId(UUID replacementProblemId) {
    this.problemId = replacementProblemId;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }
}
