package com.orbone.server.practice.entity;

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
 * 연습(Practice) 엔티티. {@code practice} 테이블과 매핑된다.
 *
 * 문제집(ProblemSet)과 기본 구조는 같지만, 연습은 기간(start_date/end_date)이 필수이고
 * 제출기한이 현재시각을 넘어가면(현재 시각 >= end_date) 조회/수정이 막혀야 한다는 정책이 있어 별도 테이블로 분리했다.
 *
 * 컬럼: id / group_id / name / start_date / end_date / created_by / created_at / updated_at
 */
@Entity
@Table(name = "practice")
public class Practice {

  @Id
  @Column(name = "id", columnDefinition = "CHAR(36)")
  private UUID id;

  @Column(name = "group_id", nullable = false, columnDefinition = "CHAR(36)")
  private UUID groupId;

  @Column(name = "name", nullable = false, length = 100)
  private String name;

  @Column(name = "start_date", nullable = false)
  private LocalDateTime startDate;

  @Column(name = "end_date", nullable = false)
  private LocalDateTime endDate;

  /** 연습을 만든 사용자 id. User 엔티티는 auth 도메인 소유라 id(UUID)만 보관한다. */
  @Column(name = "created_by", nullable = false, columnDefinition = "CHAR(36)")
  private UUID createdBy;

  @CreationTimestamp
  @Column(name = "created_at", updatable = false)
  private LocalDateTime createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at")
  private LocalDateTime updatedAt;

  protected Practice() {
    // JPA 기본 생성자
  }

  public Practice(
      UUID groupId, String name, LocalDateTime startDate, LocalDateTime endDate, UUID createdBy) {
    this.groupId = groupId;
    this.name = name;
    this.startDate = startDate;
    this.endDate = endDate;
    this.createdBy = createdBy;
  }

  @PrePersist
  private void assignIdIfAbsent() {
    if (this.id == null) {
      this.id = UUID.randomUUID();
    }
  }

  /** 이름/시작/종료 시각을 수정한다. 문제 목록은 이 메서드로 건드리지 않는다. */
  public void updateInfo(String name, LocalDateTime startDate, LocalDateTime endDate) {
    this.name = name;
    this.startDate = startDate;
    this.endDate = endDate;
  }

  /** 전달된 UTC 현재 시각이 UTC로 저장된 배타적 end_date에 도달했는지 확인한다. */
  public boolean isEndedAt(LocalDateTime currentUtc) {
    return !currentUtc.isBefore(this.endDate);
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

  public LocalDateTime getStartDate() {
    return startDate;
  }

  public LocalDateTime getEndDate() {
    return endDate;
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
