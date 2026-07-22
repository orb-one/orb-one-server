package com.orbone.server.problemset.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.orbone.server.problem.dto.ProblemResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * PUT /groups/{groupId}/problem-sets/{problemSetId} (문제집 수정) 응답 DTO.
 */
@Schema(description = "문제집 수정 응답")
public record ProblemSetUpdateResponse(
    @Schema(description = "문제집 ID") UUID problemSetId,
    @Schema(description = "그룹 ID") UUID groupId,
    @Schema(description = "수정된 문제집 이름") String name,
    @Schema(description = "수정된 문제 목록") List<ProblemResponse> problems,
    @Schema(description = "수정 시각") LocalDateTime updatedAt) {}
