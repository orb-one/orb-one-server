package com.orbone.server.problemset.dto;

import com.orbone.server.problem.dto.ProblemResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * POST /groups/{groupId}/problem-sets/{problemSetId}/problems (문제집에 문제 추가) 응답 DTO.
 * problems에는 이번에 추가한 것만이 아니라, 추가 후 문제집에 들어있는 전체 목록을 담는다.
 */
@Schema(description = "문제집에 문제 추가 응답 (전체 목록 기준)")
public record ProblemSetAddProblemsResponse(
    @Schema(description = "문제집 ID") UUID problemSetId,
    @Schema(description = "그룹 ID") UUID groupId,
    @Schema(description = "추가 후 문제집에 들어있는 전체 문제 목록") List<ProblemResponse> problems,
    @Schema(description = "수정 시각") LocalDateTime updatedAt) {}
