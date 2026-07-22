package com.orbone.server.practice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "연습 수정 응답")
public record PracticeUpdateResponse(
    @Schema(description = "연습 ID") UUID practiceId,
    @Schema(description = "그룹 ID") UUID groupId,
    @Schema(description = "수정된 연습 이름") String title,
    @Schema(description = "수정된 시작 시각") LocalDateTime startDate,
    @Schema(description = "수정된 종료 시각") LocalDateTime endDate,
    @Schema(description = "수정 시각") LocalDateTime updatedAt) {}
