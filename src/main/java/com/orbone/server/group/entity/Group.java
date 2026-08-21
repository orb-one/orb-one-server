package com.orbone.server.group.entity;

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
 * 그룹 엔티티. 컬럼정의서 기준 {@code user_group} 테이블과 매핑된다.
 *
 * 컬럼: id(UUID, PK) / name / owner_id / created_at / updated_at
 * (description 등 부가 컬럼은 컬럼정의서에 없어 포함하지 않았다.)
 *
 * MariaDB는 UUID를 자동 생성해주는 기능이 없어서, 저장 직전(@PrePersist)에
 * 애플리케이션 레벨에서 UUID.randomUUID()로 id를 채워 넣는 방식을 사용한다.
 */
@Entity
@Table(name = "user_group")
public class Group {

  @Id
  @Column(name = "id", columnDefinition = "CHAR(36)")
  private UUID id;

  @Column(name = "name", nullable = false, length = 100)
  private String name;

  /** 그룹 소유자의 user id. User 엔티티는 auth 도메인 소유라 id(UUID)만 보관한다. */
  @Column(name = "owner_id", nullable = false, columnDefinition = "CHAR(36)")
  private UUID ownerId;

  @CreationTimestamp
  @Column(name = "created_at", updatable = false)
  private LocalDateTime createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at")
  private LocalDateTime updatedAt;

  protected Group() {
    // JPA 기본 생성자
  }

  public Group(String name, UUID ownerId) {
    this.name = name;
    this.ownerId = ownerId;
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

  public String getName() {
    return name;
  }

  public UUID getOwnerId() {
    return ownerId;
  }

  public void rename(String name) {
    this.name = name;
  }

  public void transferOwnership(UUID newOwnerId) {
    this.ownerId = newOwnerId;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }
}
