package com.orbone.server.practice.time;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

/** 오프셋 포함 시각을 UTC로 정규화하고, 레거시 무오프셋 시각은 KST로 해석한다. */
public final class PracticeUtcDateTimeDeserializer extends JsonDeserializer<LocalDateTime> {

  @Override
  public LocalDateTime deserialize(JsonParser parser, DeserializationContext context)
      throws IOException {
    String rawValue = parser.getValueAsString();
    if (rawValue == null || rawValue.isBlank()) {
      throw context.weirdStringException(
          rawValue, LocalDateTime.class, "연습 시각은 ISO-8601 문자열이어야 합니다.");
    }

    try {
      return PracticeTime.offsetToUtc(OffsetDateTime.parse(rawValue));
    } catch (DateTimeParseException offsetFailure) {
      try {
        return PracticeTime.legacyKstToUtc(LocalDateTime.parse(rawValue));
      } catch (DateTimeParseException localFailure) {
        throw context.weirdStringException(
            rawValue,
            LocalDateTime.class,
            "연습 시각은 오프셋이 포함된 ISO-8601 형식이어야 합니다." + " 전환 기간에는 Asia/Seoul 기준 무오프셋 형식도 허용합니다.");
      }
    }
  }
}
