package com.orbone.server.practice.entity;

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
 * 연습(practice)과 개별 문제(problem)를 잇는 매핑 엔티티. problem_set_item과 동일한 패턴.
 * 컬럼: id / practice_id / provider / problem_id / created_at / updated_at
 */
@Entity
@Table(
    name = "practice_item",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uk_practice_item_practice_provider_problem",
            columnNames = {"practice_id", "provider", "problem_id"}))
public class PracticeItem {

  @Id
  @Column(name = "id", columnDefinition = "CHAR(36)")
  private UUID id;

  @Column(name = "practice_id", nullable = false, columnDefinition = "CHAR(36)")
  private UUID practiceId;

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

  protected PracticeItem() {
    // JPA 기본 생성자
  }

  public PracticeItem(UUID practiceId, ProblemProvider provider, String problemId) {
    this.practiceId = practiceId;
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

  public UUID getPracticeId() {
    return practiceId;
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
