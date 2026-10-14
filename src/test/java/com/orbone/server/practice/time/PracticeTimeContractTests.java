package com.orbone.server.practice.time;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.orbone.server.practice.dto.PracticeCreateRequest;
import com.orbone.server.practice.dto.PracticeUpdateRequest;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class PracticeTimeContractTests {

  private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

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
  void legacyOffsetlessInputIsTemporarilyInterpretedAsKst() throws Exception {
    PracticeUpdateRequest request =
        objectMapper.readValue(
            """
            {
              "title": "레거시 연습",
              "startDate": "2026-10-12T09:30",
              "endDate": "2026-10-12T10:30"
            }
            """,
            PracticeUpdateRequest.class);

    assertThat(request.startDate()).isEqualTo(LocalDateTime.parse("2026-10-12T00:30:00"));
    assertThat(request.endDate()).isEqualTo(LocalDateTime.parse("2026-10-12T01:30:00"));
  }
}
