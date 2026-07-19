package com.orbone.server.problemset.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * GET /groups/{groupId}/problem-sets (문제집 목록 조회) 응답에 포함되는 항목 하나.
 *
 * 목록에서는 문제 id 전체 목록까지는 필요 없다고 판단해서, 대신 문제 개수(problemCount)만 보여준다.
 * 문제 id 전체 목록이 필요하면 상세 조회(GET /groups/{groupId}/problem-sets/{problemSetId})를 쓰면 된다.
 */
@Schema(description = "문제집 목록 항목 (요약 정보)")
public record ProblemSetSummaryResponse(
    @Schema(description = "문제집 ID") UUID problemSetId,
    @Schema(description = "문제집 이름") String name,
    @Schema(description = "포함된 문제 개수", example = "5") int problemCount,
    @Schema(description = "생성한 사용자 ID") UUID createdBy,
    @Schema(description = "생성 시각") LocalDateTime createdAt) {}
