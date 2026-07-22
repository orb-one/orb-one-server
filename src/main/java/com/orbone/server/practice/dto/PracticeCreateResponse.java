package com.orbone.server.practice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.orbone.server.problem.dto.ProblemResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Schema(description = "연습 생성 응답")
public record PracticeCreateResponse(
    @Schema(description = "생성된 연습 ID") UUID practiceId,
    @Schema(description = "그룹 ID") UUID groupId,
    @Schema(description = "연습 이름") String title,
    @Schema(description = "시작 시각") LocalDateTime startDate,
    @Schema(description = "종료 시각") LocalDateTime endDate,
    @Schema(description = "포함된 문제 목록") List<ProblemResponse> problems,
    @Schema(description = "생성한 사용자 ID") UUID createdBy,
    @Schema(description = "생성 시각") LocalDateTime createdAt) {}
