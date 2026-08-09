package com.orbone.server.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "`user`")
public class UserAccount {

  @Id
  @Column(length = 36, nullable = false, columnDefinition = "CHAR(36)")
  private String id;

  @Column(length = 255, nullable = false, unique = true)
  private String username;

  @Column(length = 50)
  private String nickname;

  @Column(name = "hashed_passphrase", length = 100, nullable = false)
  private String hashedPassphrase;

  @Convert(converter = UserRoleConverter.class)
  @Column(name = "role", nullable = false, columnDefinition = "TINYINT")
  private UserRole role = UserRole.USER;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  protected UserAccount() {}

  public static UserAccount create(String username, String nickname, String hashedPassphrase) {
    LocalDateTime now = LocalDateTime.now();
    return new UserAccount(
        UUID.randomUUID().toString(),
        username,
        nickname,
        hashedPassphrase,
        UserRole.USER,
        now,
        now);
  }

  public UserAccount(
      String id,
      String username,
      String nickname,
      String hashedPassphrase,
      LocalDateTime createdAt,
      LocalDateTime updatedAt) {
    this(id, username, nickname, hashedPassphrase, UserRole.USER, createdAt, updatedAt);
  }

  public UserAccount(
      String id,
      String username,
      String nickname,
      String hashedPassphrase,
      UserRole role,
      LocalDateTime createdAt,
      LocalDateTime updatedAt) {
    this.id = id;
    this.username = username;
    this.nickname = nickname;
    this.hashedPassphrase = hashedPassphrase;
    this.role = role;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public String getId() {
    return id;
  }

  public String getUsername() {
    return username;
  }

  public String getNickname() {
    return nickname;
  }

  public String getHashedPassphrase() {
    return hashedPassphrase;
  }

  public UserRole getRole() {
    return role;
  }

  public boolean isAdmin() {
    return role == UserRole.ADMIN;
  }

  public void changePassphrase(String hashedPassphrase, LocalDateTime updatedAt) {
    this.hashedPassphrase = hashedPassphrase;
    this.updatedAt = updatedAt;
  }

  public void changeNickname(String nickname, LocalDateTime updatedAt) {
    this.nickname = nickname;
    this.updatedAt = updatedAt;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }
}
