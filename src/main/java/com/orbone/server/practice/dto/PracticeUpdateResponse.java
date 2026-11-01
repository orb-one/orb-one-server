package com.orbone.server.practice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "연습 수정 응답")
public record PracticeUpdateResponse(
    @Schema(description = "연습 ID") UUID practiceId,
    @Schema(description = "그룹 ID") UUID groupId,
    @Schema(description = "수정된 연습 이름") String title,
    @Schema(description = "수정된 UTC 시작 시각") Instant startDate,
    @Schema(description = "수정된 UTC 종료 시각") Instant endDate,
    @Schema(description = "UTC 수정 시각") Instant updatedAt) {}
