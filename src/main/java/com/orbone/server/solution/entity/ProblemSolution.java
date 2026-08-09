package com.orbone.server.solution.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * 풀이 엔티티. {@code problem_solution} 테이블과 매핑된다.
 *
 * <p>컬럼: id / user_id / problem_id / is_solved / is_draft / language / memory_usage /
 * time_elapsed / code / solution(설명) / created_at / updated_at
 *
 * <p>created_at/updated_at을 제외한 나머지 컬럼은 DB 레벨에서는 NULL을 허용한다. 다만 실제
 * 등록 API(SolutionCreateRequest)에서는 problemId/language/code는 필수로 받도록 했다
 * (풀이 자체가 성립하려면 최소한 이 세 가지는 있어야 의미가 있다고 판단함).
 */
@Entity
@Table(name = "problem_solution")
public class ProblemSolution {

  @Id
  @Column(name = "id", columnDefinition = "CHAR(36)")
  private UUID id;

  /** 작성자 user id. user 테이블의 PK가 String(UUID 문자열) 타입이라 동일하게 맞췄다. */
  @Column(name = "user_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
  private String userId;

  @Column(name = "problem_id", nullable = false, columnDefinition = "CHAR(36)")
  private UUID problemId;

  @Column(name = "is_solved")
  private Boolean isSolved;

  @Column(name = "is_draft")
  private Boolean isDraft;

  @Column(name = "language", length = 30)
  private String language;

  @Column(name = "memory_usage")
  private Integer memoryUsage;

  @Column(name = "time_elapsed")
  private Integer timeElapsed;

  //  @Lob
  @Column(name = "code", columnDefinition = "TEXT")
  private String code;

  /** 풀이 설명(접근 방법 등). 컬럼정의서 상 컬럼명은 "solution"이라 헷갈릴 수 있어 필드명은 description으로 두지 않고 그대로 solution 유지. */
  //  @Lob
  @Column(name = "solution", columnDefinition = "TEXT")
  private String solution;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  @Column(name = "delete_scheduled_at")
  private LocalDateTime deleteScheduledAt;

  protected ProblemSolution() {
    // JPA 기본 생성자
  }

  public ProblemSolution(
      String userId,
      UUID problemId,
      String language,
      String code,
      Boolean isSolved,
      Boolean isDraft,
      Integer memoryUsage,
      Integer timeElapsed,
      String solution) {
    this.id = UUID.randomUUID();
    this.userId = userId;
    this.problemId = problemId;
    this.language = language;
    this.code = code;
    this.isSolved = isSolved;
    this.isDraft = isDraft;
    this.memoryUsage = memoryUsage;
    this.timeElapsed = timeElapsed;
    this.solution = solution;
  }

  public UUID getId() {
    return id;
  }

  public String getUserId() {
    return userId;
  }

  public UUID getProblemId() {
    return problemId;
  }

  public Boolean getIsSolved() {
    return isSolved;
  }

  public Boolean getIsDraft() {
    return isDraft;
  }

  public String getLanguage() {
    return language;
  }

  public Integer getMemoryUsage() {
    return memoryUsage;
  }

  public Integer getTimeElapsed() {
    return timeElapsed;
  }

  public String getCode() {
    return code;
  }

  public String getSolution() {
    return solution;
  }

  public void updateDetails(
      String language,
      String code,
      Boolean isSolved,
      Boolean isDraft,
      Integer memoryUsage,
      Integer timeElapsed,
      String solution) {
    this.language = language;
    this.code = code;
    this.isSolved = isSolved;
    this.isDraft = isDraft;
    this.memoryUsage = memoryUsage;
    this.timeElapsed = timeElapsed;
    this.solution = solution;
  }

  /** 삭제 요청 시각을 기록해 5분 동안 복구할 수 있도록 한다. */
  public void scheduleDeletion(LocalDateTime deletedAt) {
    this.deleteScheduledAt = deletedAt;
  }

  public void restore() {
    this.deleteScheduledAt = null;
  }

  public boolean isDeleted() {
    return deleteScheduledAt != null;
  }

  public boolean isDeletionExpired(LocalDateTime now) {
    return deleteScheduledAt != null && !now.isBefore(deleteScheduledAt.plusMinutes(5));
  }

  public LocalDateTime getDeleteScheduledAt() {
    return deleteScheduledAt;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }
}
