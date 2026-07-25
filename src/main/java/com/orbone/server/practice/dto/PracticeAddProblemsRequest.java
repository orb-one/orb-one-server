package com.orbone.server.practice.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.orbone.server.problem.dto.ProblemRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

/**
 * POST /groups/{groupId}/practices/{practiceId}/problems (연습에 문제 등록) 요청 DTO.
 *
 * 문제집의 문제 추가 API와 동일한 정책: 기존 목록은 유지하고 새 문제만 추가하며,
 * 요청받은 문제 id 중 이미 등록된 것이 하나라도 있으면 요청 전체를 거부한다.
 * 또한 연습이 이미 종료(현재 시각 > end_date)된 상태면 등록 자체가 거부된다.
 */
@Schema(description = "연습에 문제 등록 요청 (기존 목록 유지, 새 문제만 추가)")
public record PracticeAddProblemsRequest(
    @NotEmpty(message = "등록할 문제는 최소 1개 이상이어야 합니다.") @Schema(description = "등록할 문제 목록")
        List<@Valid ProblemRequest> problems,
    @NotNull(message = "requesterId는 필수입니다.")
        @Schema(description = "등록을 요청하는 사용자 ID. 추후 인증 붙으면 제거될 임시 필드.")
        UUID requesterId) {
  @JsonCreator
  public PracticeAddProblemsRequest(
      @JsonProperty("problems") List<@Valid ProblemRequest> problems,
      @JsonProperty("requesterId") UUID requesterId) {
    this.problems = problems;
    this.requesterId = requesterId;
  }
}
