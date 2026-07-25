package com.orbone.server.practice.dto;

import com.orbone.server.problem.dto.ProblemResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Schema(description = "연습에 문제 등록 응답 (전체 목록 기준)")
public record PracticeAddProblemsResponse(
    @Schema(description = "연습 ID") UUID practiceId,
    @Schema(description = "그룹 ID") UUID groupId,
    @Schema(description = "등록 후 연습에 들어있는 전체 문제 목록") List<ProblemResponse> problems,
    @Schema(description = "수정 시각") LocalDateTime updatedAt) {}
