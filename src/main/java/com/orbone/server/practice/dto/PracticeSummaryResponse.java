package com.orbone.server.practice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "연습 목록 항목")
public record PracticeSummaryResponse(
    @Schema(description = "연습 ID") UUID practiceId,
    @Schema(description = "그룹 ID") UUID groupId,
    @Schema(description = "연습 이름") String title,
    @Schema(description = "UTC 시작 시각") Instant startDate,
    @Schema(description = "UTC 종료 시각") Instant endDate,
    @Schema(description = "생성한 사용자 ID") UUID createdBy,
    @Schema(description = "UTC 생성 시각") Instant createdAt,
    @Schema(description = "UTC 수정 시각") Instant updatedAt) {}
