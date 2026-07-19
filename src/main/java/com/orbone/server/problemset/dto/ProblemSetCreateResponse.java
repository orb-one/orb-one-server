package com.orbone.server.problemset.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * POST /groups/{groupId}/problem-sets (문제집 생성) 응답 DTO.
 */
@Schema(description = "문제집 생성 응답")
public record ProblemSetCreateResponse(
    @Schema(description = "생성된 문제집 ID", example = "6f9619ff-8b86-d011-b42d-00c04fc964ff")
        UUID problemSetId,
    @Schema(description = "그룹 ID") UUID groupId,
    @Schema(description = "문제집 이름") String name,
    @Schema(description = "포함된 문제 id 목록") List<UUID> problemIds,
    @Schema(description = "생성한 사용자 ID") UUID createdBy,
    @Schema(description = "생성 시각") LocalDateTime createdAt) {}
