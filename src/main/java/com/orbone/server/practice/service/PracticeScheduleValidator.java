package com.orbone.server.practice.service;

import com.orbone.server.practice.time.PracticeTime;
import java.time.LocalDateTime;

/** 연습 생성·수정 요청의 UTC 기간 경계를 검증한다. */
final class PracticeScheduleValidator {

  private PracticeScheduleValidator() {}

  static void validate(LocalDateTime startDate, LocalDateTime endDate) {
    if (!startDate.isBefore(endDate)) {
      throw new PracticeInvalidEndDateException(
          "종료 시각은 시작 시각보다 이후여야 합니다. startDate=" + startDate + ", endDate=" + endDate);
    }

    if (!endDate.isAfter(PracticeTime.nowUtc())) {
      throw new PracticeInvalidEndDateException("종료 시각은 현재 시각보다 이후여야 합니다. endDate=" + endDate);
    }
  }
}
