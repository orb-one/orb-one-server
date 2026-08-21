package com.orbone.server.problemset.dto;

import com.orbone.server.problem.dto.ProblemResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "문제집 문제 교체 응답")
public record ProblemSetReplaceProblemResponse(
    @Schema(description = "문제집 ID") UUID problemSetId,
    @Schema(description = "그룹 ID") UUID groupId,
    @Schema(description = "교체 전 문제 ID") UUID previousProblemId,
    @Schema(description = "교체된 문제") ProblemResponse problem,
    @Schema(description = "수정 시각") LocalDateTime updatedAt) {}
