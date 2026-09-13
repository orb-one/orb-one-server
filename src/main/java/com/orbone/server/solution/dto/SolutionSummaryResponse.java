package com.orbone.server.solution.dto;

import com.orbone.server.problem.ProblemProvider;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * GET /solutions 응답에 포함되는 항목 하나 (요약 정보).
 * 소스 코드/풀이 설명 등 무거운 필드는 상세 조회(GET /solutions/{solutionId})에서만 내려준다.
 */
@Schema(description = "풀이 목록 항목 (요약 정보)")
public record SolutionSummaryResponse(
    @Schema(description = "풀이 ID") UUID solutionId,
    @Schema(description = "문제 ID") UUID problemId,
    @Schema(description = "작성자 ID") String userId,
    @Schema(description = "작성자 닉네임") String authorNickname,
    @Schema(description = "문제 이름") String problemName,
    @Schema(description = "문제 제공자", example = "BOJ") ProblemProvider problemProvider,
    @Schema(description = "제공자별 문제 번호", example = "1000") String problemNumber,
    @Schema(description = "제공자별 원본 난이도", example = "GOLD_3", nullable = true)
        String problemDifficulty,
    @Schema(description = "사용 언어") String language,
    @Schema(description = "정답 여부") Boolean isSolved,
    @Schema(description = "임시 저장 여부") Boolean isDraft,
    @Schema(description = "작성 시각") LocalDateTime createdAt) {}
