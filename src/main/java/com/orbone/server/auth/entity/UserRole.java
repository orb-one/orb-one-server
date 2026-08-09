package com.orbone.server.auth.entity;

/** 전역 서비스 권한. 그룹 내 역할과 분리해 관리한다. */
public enum UserRole {
  USER(0),
  ADMIN(1);

  private final int code;

  UserRole(int code) {
    this.code = code;
  }

  public int getCode() {
    return code;
  }

  public static UserRole fromCode(int code) {
    for (UserRole role : values()) {
      if (role.code == code) {
        return role;
      }
    }
    throw new IllegalArgumentException("알 수 없는 사용자 role 코드입니다: " + code);
  }
}
