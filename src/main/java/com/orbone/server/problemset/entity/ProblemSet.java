package com.orbone.server.problemset.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * 문제집 엔티티. {@code problem_set} 테이블과 매핑된다.
 *
 * 이전에는 문제집과 연습이 같은 테이블(start_date/end_date 포함)을 공유하는 구조였지만,
 * 연습은 기간 개념이 필요하고 문제집은 필요 없어서 서로 다른 테이블로 분리했다.
 * 이 엔티티는 오직 "문제집"만을 위한 것이며, 연습(Practice)은 이 테이블과 무관한
 * 별도 테이블로 나중에 다시 설계할 예정이다.
 *
 * 컬럼: id / group_id / name / created_by / created_at / updated_at
 */
@Entity
@Table(name = "problem_set")
public class ProblemSet {

  @Id
  @Column(name = "id", columnDefinition = "CHAR(36)")
  private UUID id;

  /** 문제집이 속한 그룹. user_group 테이블 FK. */
  @Column(name = "group_id", nullable = false, columnDefinition = "CHAR(36)")
  private UUID groupId;

  @Column(name = "name", nullable = false, length = 100)
  private String name;

  /**
   * 문제집을 만든 사용자 id. User 엔티티는 auth 도메인 소유라 id(UUID)만 보관한다.
   * "그룹 멤버 누구나 생성 가능하고 각자 따로 관리한다"는 요구사항을 지원하기 위해 추가했다.
   * (삭제 API에서 현재 멤버인 생성자 또는 그룹 OWNER 권한 확인에 사용한다.)
   */
  @Column(name = "created_by", nullable = false, columnDefinition = "CHAR(36)")
  private UUID createdBy;

  @CreationTimestamp
  @Column(name = "created_at", updatable = false)
  private LocalDateTime createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at")
  private LocalDateTime updatedAt;

  protected ProblemSet() {
    // JPA 기본 생성자
  }

  public ProblemSet(UUID groupId, String name, UUID createdBy) {
    this.groupId = groupId;
    this.name = name;
    this.createdBy = createdBy;
  }

  @PrePersist
  private void assignIdIfAbsent() {
    if (this.id == null) {
      this.id = UUID.randomUUID();
    }
  }

  /** 문제집 이름을 수정한다. (PUT /groups/{groupId}/problem-sets/{problemSetId}에서 사용) */
  public void updateName(String name) {
    this.name = name;
  }

  public UUID getId() {
    return id;
  }

  public UUID getGroupId() {
    return groupId;
  }

  public String getName() {
    return name;
  }

  public UUID getCreatedBy() {
    return createdBy;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }
}
