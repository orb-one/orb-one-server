package com.orbone.server.practice.dto;

import com.orbone.server.problem.dto.ProblemResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "연습 생성 응답")
public record PracticeCreateResponse(
    @Schema(description = "생성된 연습 ID") UUID practiceId,
    @Schema(description = "그룹 ID") UUID groupId,
    @Schema(description = "연습 이름") String title,
    @Schema(description = "UTC 시작 시각", example = "2026-07-19T15:00:00Z") Instant startDate,
    @Schema(description = "UTC 종료 시각", example = "2026-07-27T15:00:00Z") Instant endDate,
    @Schema(description = "포함된 문제 목록") List<ProblemResponse> problems,
    @Schema(description = "생성한 사용자 ID") UUID createdBy,
    @Schema(description = "UTC 생성 시각", example = "2026-07-19T12:00:00Z") Instant createdAt) {}
