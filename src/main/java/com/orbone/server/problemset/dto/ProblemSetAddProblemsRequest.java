package com.orbone.server.problemset.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

/**
 * POST /groups/{groupId}/problem-sets/{problemSetId}/problems (문제집에 문제 추가) 요청 DTO.
 *
 * 수정(ProblemSetUpdateRequest)과 다르게, 기존 문제 목록은 그대로 두고 요청받은 문제만 추가한다
 * (전체 교체가 아니라 "추가" 방식). 이미 문제집에 들어있는 문제 id는 무시하고 건너뛴다.
 *
 * requesterId는 "생성한 사람만 추가 가능"한지 확인하기 위한 임시 필드다 (수정 API와 동일한 정책).
 */
@Schema(description = "문제집에 문제 추가 요청 (기존 목록 유지, 새 문제만 추가)")
public record ProblemSetAddProblemsRequest(
    @NotEmpty(message = "추가할 문제 id는 최소 1개 이상이어야 합니다.") @Schema(description = "추가할 문제 id 목록")
        List<UUID> problemIds,
    @NotNull(message = "requesterId는 필수입니다.")
        @Schema(description = "추가를 요청하는 사용자 ID. 추후 인증 붙으면 제거될 임시 필드.")
        UUID requesterId) {
  @JsonCreator
  public ProblemSetAddProblemsRequest(
      @JsonProperty("problemIds") List<UUID> problemIds,
      @JsonProperty("requesterId") UUID requesterId) {
    this.problemIds = problemIds;
    this.requesterId = requesterId;
  }
}
