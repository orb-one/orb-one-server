package com.orbone.server.practice.time;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.orbone.server.practice.dto.PracticeCreateRequest;
import com.orbone.server.practice.dto.PracticeUpdateRequest;
import com.orbone.server.practice.entity.Practice;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class PracticeTimeContractTests {

  private final ObjectMapper objectMapper = JsonMapper.builder().build();

  @Test
  void offsetInputIsNormalizedToUtc() throws Exception {
    PracticeCreateRequest request =
        objectMapper.readValue(
            """
            {
              "title": "시간대 연습",
              "startDate": "2026-10-12T09:30+09:00",
              "endDate": "2026-10-12T10:30+09:00",
              "problemIds": ["11111111-1111-4111-8111-111111111111"]
            }
            """,
            PracticeCreateRequest.class);

    assertThat(request.startDate()).isEqualTo(LocalDateTime.parse("2026-10-12T00:30:00"));
    assertThat(request.endDate()).isEqualTo(LocalDateTime.parse("2026-10-12T01:30:00"));
  }

  @Test
  void zInputKeepsTheSameUtcWallTime() throws Exception {
    PracticeUpdateRequest request =
        objectMapper.readValue(
            """
            {
              "title": "UTC 연습",
              "startDate": "2026-10-12T00:30:00Z",
              "endDate": "2026-10-12T01:30:00Z"
            }
            """,
            PracticeUpdateRequest.class);

    assertThat(request.startDate()).isEqualTo(LocalDateTime.parse("2026-10-12T00:30:00"));
    assertThat(request.endDate()).isEqualTo(LocalDateTime.parse("2026-10-12T01:30:00"));
  }

  @Test
  void offsetlessCreateInputIsRejected() {
    assertThatThrownBy(
            () ->
                objectMapper.readValue(
                    """
                    {
                      "title": "무오프셋 연습",
                      "startDate": "2026-10-12T09:30",
                      "endDate": "2026-10-12T10:30",
                      "problemIds": ["11111111-1111-4111-8111-111111111111"]
                    }
                    """,
                    PracticeCreateRequest.class))
        .hasMessageContaining("오프셋이 포함된 ISO-8601 형식");
  }

  @Test
  void offsetlessUpdateInputIsRejected() {
    assertThatThrownBy(
            () ->
                objectMapper.readValue(
                    """
                    {
                      "title": "무오프셋 연습",
                      "startDate": "2026-10-12T09:30",
                      "endDate": "2026-10-12T10:30"
                    }
                    """,
                    PracticeUpdateRequest.class))
        .hasMessageContaining("오프셋이 포함된 ISO-8601 형식");
  }

  @Test
  void practiceEndsAtTheExclusiveUtcBoundary() {
    LocalDateTime endDate = LocalDateTime.parse("2026-10-12T15:00:00");
    Practice practice =
        new Practice(UUID.randomUUID(), "경계 테스트", endDate.minusDays(1), endDate, UUID.randomUUID());

    assertThat(practice.isEndedAt(endDate.minusNanos(1))).isFalse();
    assertThat(practice.isEndedAt(endDate)).isTrue();
    assertThat(practice.isEndedAt(endDate.plusSeconds(1))).isTrue();
  }
}
