package com.orbone.server.group.entity;

import com.orbone.server.group.GroupRole;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;

/**
 * 계정(User)과 그룹(Group)의 N:M 관계를 표현하는 브릿지 엔티티.
 * 컬럼정의서 기준 {@code user_group_member} 테이블과 매핑된다.
 *
 * 컬럼: id(UUID, PK) / group_id / user_id / role(TINYINT: 0=일반,2=소유자) / joined_at
 * (group_id, user_id) 조합은 유일해야 한다 (한 사용자가 같은 그룹에 중복 가입 불가).
 */
@Entity
@Table(
    name = "user_group_member",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uk_user_group_member_group_user",
            columnNames = {"group_id", "user_id"}))
public class GroupMember {

  @Id
  @Column(name = "id", columnDefinition = "CHAR(36)")
  private UUID id;

  @Column(name = "group_id", nullable = false, columnDefinition = "CHAR(36)")
  private UUID groupId;

  /** user 테이블 FK. User 엔티티는 auth 도메인 소유라 id(UUID)만 보관한다. */
  @Column(name = "user_id", nullable = false, columnDefinition = "CHAR(36)")
  private UUID userId;

  /** role은 GroupRoleConverter를 통해 TINYINT(0/2) <-> GroupRole enum으로 변환된다. */
  @Convert(converter = GroupRoleConverter.class)
  @Column(name = "role", nullable = false, columnDefinition = "TINYINT")
  private GroupRole role;

  @CreationTimestamp
  @Column(name = "joined_at", updatable = false)
  private LocalDateTime joinedAt;

  protected GroupMember() {
    // JPA 기본 생성자
  }

  public GroupMember(UUID groupId, UUID userId, GroupRole role) {
    this.groupId = groupId;
    this.userId = userId;
    this.role = role;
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

  public UUID getGroupId() {
    return groupId;
  }

  public UUID getUserId() {
    return userId;
  }

  public GroupRole getRole() {
    return role;
  }

  public void changeRole(GroupRole role) {
    this.role = role;
  }

  public LocalDateTime getJoinedAt() {
    return joinedAt;
  }
}
