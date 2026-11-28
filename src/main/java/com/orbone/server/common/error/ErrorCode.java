package com.orbone.server.common.error;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.http.HttpStatus;

@Schema(description = "애플리케이션 오류 코드")
public enum ErrorCode {
  UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "인증이 필요합니다."),
  INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."),
  INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "Refresh Token이 유효하지 않습니다."),
  DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 가입된 이메일입니다."),
  USER_OWNS_GROUP(HttpStatus.CONFLICT, "소유 중인 그룹의 소유권을 이전하거나 그룹을 폐쇄한 뒤 탈퇴할 수 있습니다."),
  GROUP_OWNER_CANNOT_LEAVE(HttpStatus.CONFLICT, "그룹 소유자는 소유권을 이전하거나 그룹을 폐쇄한 뒤 탈퇴할 수 있습니다."),
  FORBIDDEN(HttpStatus.FORBIDDEN, "요청을 수행할 권한이 없습니다."),
  INVALID_FIELD(HttpStatus.BAD_REQUEST, "요청 값이 올바르지 않습니다."),
  MALFORMED_REQUEST(HttpStatus.BAD_REQUEST, "요청 본문 형식이 올바르지 않습니다."),
  INVALID_PATH_VARIABLE(HttpStatus.BAD_REQUEST, "요청 경로 값이 올바르지 않습니다."),
  RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "요청 횟수 제한을 초과했습니다."),
  CAPTCHA_INVALID(HttpStatus.BAD_REQUEST, "CAPTCHA 검증에 실패했습니다."),
  METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 HTTP 메서드입니다."),
  UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 콘텐츠 형식입니다."),
  INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다."),
  DUPLICATE_PROBLEM_IN_REQUEST(HttpStatus.BAD_REQUEST, "요청에 중복된 문제가 포함되어 있습니다."),

  // Group
  GROUP_NOT_FOUND(HttpStatus.NOT_FOUND, "그룹을 찾을 수 없습니다."),
  GROUP_ALREADY_JOINED(HttpStatus.CONFLICT, "이미 가입한 그룹입니다."),
  GROUP_MEMBERSHIP_REQUIRED(HttpStatus.FORBIDDEN, "그룹 멤버만 조회할 수 있습니다."),
  GROUP_OWNER_REQUIRED(HttpStatus.FORBIDDEN, "그룹 소유자만 수행할 수 있습니다."),
  GROUP_MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "그룹 멤버를 찾을 수 없습니다."),
  GROUP_OWNERSHIP_TRANSFER_INVALID(HttpStatus.BAD_REQUEST, "자기 자신에게는 소유권을 이전할 수 없습니다."),
  GROUP_MEMBER_REMOVAL_INVALID(HttpStatus.BAD_REQUEST, "그룹 OWNER 자신은 강퇴할 수 없습니다."),
  GROUP_NOT_EMPTY(HttpStatus.CONFLICT, "그룹 OWNER 외 멤버가 남아 있어 그룹을 폐쇄할 수 없습니다."),

  // Problem
  PROBLEM_NOT_FOUND(HttpStatus.NOT_FOUND, "문제를 찾을 수 없습니다."),
  DUPLICATE_PROBLEM(HttpStatus.CONFLICT, "이미 등록된 문제입니다."),

  // Problem Set
  PROBLEM_SET_NOT_FOUND(HttpStatus.NOT_FOUND, "문제집을 찾을 수 없습니다."),
  PROBLEM_SET_FORBIDDEN(HttpStatus.FORBIDDEN, "문제집에 대한 권한이 없습니다."),
  PROBLEM_ALREADY_IN_SET(HttpStatus.CONFLICT, "이미 문제집에 포함된 문제가 있습니다."),
  PROBLEM_NOT_IN_SET(HttpStatus.NOT_FOUND, "문제집에 포함된 문제를 찾을 수 없습니다."),
  INSUFFICIENT_PROBLEM_CANDIDATES(HttpStatus.CONFLICT, "조건에 맞는 문제가 부족합니다."),

  // Practice
  PRACTICE_NOT_FOUND(HttpStatus.NOT_FOUND, "연습을 찾을 수 없습니다."),
  PRACTICE_FORBIDDEN(HttpStatus.FORBIDDEN, "연습에 대한 권한이 없습니다."),
  PRACTICE_ALREADY_ENDED(HttpStatus.CONFLICT, "종료된 연습은 조회하거나 수정할 수 없습니다."),
  PRACTICE_INVALID_END_DATE(HttpStatus.BAD_REQUEST, "종료 시각은 시작 시각과 현재 시각보다 이후여야 합니다."),
  PROBLEM_NOT_IN_PRACTICE(HttpStatus.NOT_FOUND, "연습에 포함된 문제를 찾을 수 없습니다."),
  PRACTICE_MINIMUM_PROBLEM_REQUIRED(HttpStatus.CONFLICT, "연습에는 최소 1개의 문제가 필요합니다."),
  PROBLEM_ALREADY_IN_PRACTICE(HttpStatus.CONFLICT, "이미 연습에 포함된 문제가 있습니다."),

  // Solution
  SOLUTION_NOT_FOUND(HttpStatus.NOT_FOUND, "풀이를 찾을 수 없습니다.");

  private final HttpStatus status;
  private final String message;

  ErrorCode(HttpStatus status, String message) {
    this.status = status;
    this.message = message;
  }

  public HttpStatus status() {
    return status;
  }

  public String message() {
    return message;
  }
}
