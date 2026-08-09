package com.orbone.server.support.fixture;

import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.entity.UserRole;
import java.time.LocalDateTime;
import java.util.UUID;

/** 테스트에서 사용할 사용자 계정 fixture. */
public final class UserAccountFixture {

  private static final String DEFAULT_HASHED_PASSPHRASE = "hashed-password";

  private UserAccountFixture() {}

  public static UserAccount user() {
    String id = UUID.randomUUID().toString();
    return user(id, id + "@example.com", "tester");
  }

  public static UserAccount user(String id) {
    return user(id, id + "@example.com", "tester");
  }

  public static UserAccount user(String id, String username, String nickname) {
    return account(id, username, nickname, UserRole.USER);
  }

  public static UserAccount admin(String id) {
    return account(id, id + "@example.com", "admin", UserRole.ADMIN);
  }

  private static UserAccount account(String id, String username, String nickname, UserRole role) {
    LocalDateTime now = LocalDateTime.now();
    return new UserAccount(id, username, nickname, DEFAULT_HASHED_PASSPHRASE, role, now, now);
  }
}
