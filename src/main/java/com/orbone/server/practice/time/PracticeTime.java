package com.orbone.server.practice.time;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** 연습 기간의 API 입력과 DB 저장 시각을 UTC 기준으로 변환한다. */
public final class PracticeTime {

  /** 오프셋이 없는 레거시 API 입력을 해석하는 임시 호환 시간대. */
  public static final ZoneId LEGACY_INPUT_ZONE = ZoneId.of("Asia/Seoul");

  private PracticeTime() {}

  public static LocalDateTime offsetToUtc(OffsetDateTime value) {
    return LocalDateTime.ofInstant(value.toInstant(), ZoneOffset.UTC);
  }

  public static LocalDateTime legacyKstToUtc(LocalDateTime value) {
    return LocalDateTime.ofInstant(value.atZone(LEGACY_INPUT_ZONE).toInstant(), ZoneOffset.UTC);
  }

  public static Instant utcToInstant(LocalDateTime value) {
    return value == null ? null : value.toInstant(ZoneOffset.UTC);
  }

  public static LocalDateTime nowUtc() {
    return LocalDateTime.ofInstant(Instant.now(), ZoneOffset.UTC);
  }
}
