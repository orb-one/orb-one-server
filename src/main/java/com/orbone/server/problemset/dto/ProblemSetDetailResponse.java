package com.orbone.server.problemset.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.orbone.server.problem.dto.ProblemResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * GET /groups/{groupId}/problem-sets/{problemSetId} (문제집 상세 조회) 응답 DTO.
 * 문제집 메타데이터와 현재 페이지에 포함된 문제 목록을 내려준다.
 */
@Schema(description = "문제집 상세 정보")
public record ProblemSetDetailResponse(
    @Schema(description = "문제집 ID") UUID problemSetId,
    @Schema(description = "그룹 ID") UUID groupId,
    @Schema(description = "문제집 이름") String name,
    @Schema(description = "현재 페이지에 포함된 문제 목록") List<ProblemResponse> items,
    @Schema(description = "현재 페이지 번호(0부터 시작)", example = "0") int page,
    @Schema(description = "요청한 페이지 크기", example = "20") int size,
    @Schema(description = "문제집에 포함된 전체 문제 수", example = "42") long totalCount,
    @Schema(description = "다음 페이지 존재 여부", example = "true") boolean hasNext,
    @Schema(description = "생성한 사용자 ID") UUID createdBy,
    @Schema(description = "생성 시각") LocalDateTime createdAt,
    @Schema(description = "수정 시각") LocalDateTime updatedAt) {

  public ProblemSetDetailResponse(
      UUID problemSetId,
      UUID groupId,
      String name,
      List<ProblemResponse> problems,
      UUID createdBy,
      LocalDateTime createdAt,
      LocalDateTime updatedAt) {
    this(
        problemSetId,
        groupId,
        name,
        problems,
        0,
        Math.max(1, problems.size()),
        problems.size(),
        false,
        createdBy,
        createdAt,
        updatedAt);
  }

  /** 기존 내부 호출 코드와의 호환용 접근자. API JSON에는 items만 노출한다. */
  @JsonIgnore
  public List<ProblemResponse> problems() {
    return items;
  }
}
