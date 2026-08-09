package com.orbone.server.solution.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * GET /solutions/{solutionId} (풀이 상세 조회) 응답 DTO.
 * 목록과 달리 소스 코드/풀이 설명까지 포함한 전체 정보를 내려준다.
 */
@Schema(description = "풀이 상세 정보")
public record SolutionDetailResponse(
    @Schema(description = "풀이 ID") UUID solutionId,
    @Schema(description = "문제 ID") UUID problemId,
    @Schema(description = "작성자 ID") String userId,
    @Schema(description = "작성자 닉네임") String authorNickname,
    @Schema(description = "사용 언어") String language,
    @Schema(description = "소스 코드") String code,
    @Schema(description = "풀이 설명") String description,
    @Schema(description = "정답 여부") Boolean isSolved,
    @Schema(description = "임시 저장 여부") Boolean isDraft,
    @Schema(description = "메모리 사용량") Integer memoryUsage,
    @Schema(description = "실행 시간") Integer timeElapsed,
    @Schema(description = "작성 시각") LocalDateTime createdAt,
    @Schema(description = "수정 시각") LocalDateTime updatedAt) {}
