package com.orbone.server.practice.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.orbone.server.problem.dto.ProblemRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

/**
 * POST /groups/{groupId}/practices/{practiceId}/problems (연습에 문제 등록) 요청 DTO.
 *
 * 문제집의 문제 추가 API와 동일한 정책: 기존 목록은 유지하고 새 문제만 추가하며,
 * 요청받은 문제 id 중 이미 등록된 것이 하나라도 있으면 요청 전체를 거부한다.
 * 또한 연습이 이미 종료(현재 시각 > end_date)된 상태면 등록 자체가 거부된다.
 *
 * 등록 요청자는 access_token Cookie의 인증 principal로 결정한다 (ID 위조 방지를 위해 body에서 제거함).
 */
@Schema(description = "연습에 문제 등록 요청 (기존 목록 유지, 새 문제만 추가)")
public record PracticeAddProblemsRequest(
    @Valid @Schema(description = "등록할 문제 목록 (레거시 호환; problemIds로 마이그레이션 예정)", deprecated = true)
        List<ProblemRequest> problems,
    @Schema(description = "등록할 기존 전역 문제 ID 목록") List<@NotNull UUID> problemIds) {
  @JsonCreator
  public PracticeAddProblemsRequest(
      @JsonProperty("problems") List<ProblemRequest> problems,
      @JsonProperty("problemIds") List<UUID> problemIds) {
    this.problems = problems;
    this.problemIds = problemIds;
  }

  public PracticeAddProblemsRequest(List<UUID> problemIds) {
    this(null, problemIds);
  }

  @AssertTrue(message = "등록할 문제는 최소 1개 이상이어야 합니다.")
  @JsonIgnore
  @Schema(hidden = true)
  public boolean hasProblemInput() {
    return (problems != null && !problems.isEmpty())
        || (problemIds != null && !problemIds.isEmpty());
  }
}
