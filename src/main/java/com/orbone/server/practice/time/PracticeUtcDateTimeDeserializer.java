package com.orbone.server.practice.time;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/** 오프셋 포함 시각을 UTC로 정규화한다. */
public final class PracticeUtcDateTimeDeserializer extends ValueDeserializer<LocalDateTime> {

  @Override
  public LocalDateTime deserialize(JsonParser parser, DeserializationContext context) {
    String rawValue = parser.getValueAsString();
    if (rawValue == null || rawValue.isBlank()) {
      throw context.weirdStringException(
          rawValue, LocalDateTime.class, "연습 시각은 ISO-8601 문자열이어야 합니다.");
    }

    try {
      return PracticeTime.offsetToUtc(OffsetDateTime.parse(rawValue));
    } catch (DateTimeParseException exception) {
      throw context.weirdStringException(
          rawValue, LocalDateTime.class, "연습 시각은 오프셋이 포함된 ISO-8601 형식이어야 합니다.");
    }
  }
}
