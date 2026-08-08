package com.orbone.server.solution.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * GET /solutions (풀이 목록 조회) 응답 DTO.
 *
 * <p>조회 우선순위:
 *
 * <ol>
 *   <li>userId가 있으면: 그 계정이 작성한 풀이 전체 조회
 *   <li>userId는 없고 problemId만 있으면: 그 문제에 대한 모든 사용자의 풀이 조회
 *   <li>둘 다 없으면: 전체 풀이 조회 (다른 사람 풀이 포함)
 * </ol>
 *
 * <p>어떤 경우든 다른 사람의 임시 저장(is_draft=true) 풀이는 목록에서 제외된다
 * (자기 자신의 임시 저장 풀이만 자신에게 보임).
 */
@Schema(description = "풀이 목록 조회 응답")
public record SolutionListResponse(
    @Schema(description = "조회된 풀이 목록") List<SolutionSummaryResponse> solutions,
    @Schema(description = "0부터 시작하는 현재 페이지") int page,
    @Schema(description = "페이지 크기") int size,
    @Schema(description = "전체 풀이 수") long totalElements,
    @Schema(description = "전체 페이지 수") int totalPages) {}
