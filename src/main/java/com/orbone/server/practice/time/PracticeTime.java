package com.orbone.server.practice.time;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** 연습 기간의 API 입력과 DB 저장 시각을 UTC 기준으로 변환한다. */
public final class PracticeTime {

  private PracticeTime() {}

  public static LocalDateTime offsetToUtc(OffsetDateTime value) {
    return LocalDateTime.ofInstant(value.toInstant(), ZoneOffset.UTC);
  }

  public static Instant utcToInstant(LocalDateTime value) {
    return value == null ? null : value.toInstant(ZoneOffset.UTC);
  }

  public static LocalDateTime nowUtc() {
    return LocalDateTime.ofInstant(Instant.now(), ZoneOffset.UTC);
  }
}
