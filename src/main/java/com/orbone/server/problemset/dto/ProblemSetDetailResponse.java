package com.orbone.server.problemset.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.orbone.server.problem.dto.ProblemResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * GET /groups/{groupId}/problem-sets/{problemSetId} (문제집 상세 조회) 응답 DTO.
 * 목록 조회와 달리, 포함된 문제 id 전체 목록까지 내려준다.
 */
@Schema(description = "문제집 상세 정보")
public record ProblemSetDetailResponse(
    @Schema(description = "문제집 ID") UUID problemSetId,
    @Schema(description = "그룹 ID") UUID groupId,
    @Schema(description = "문제집 이름") String name,
    @Schema(description = "포함된 문제 목록") List<ProblemResponse> problems,
    @Schema(description = "생성한 사용자 ID") UUID createdBy,
    @Schema(description = "생성 시각") LocalDateTime createdAt,
    @Schema(description = "수정 시각") LocalDateTime updatedAt) {}
