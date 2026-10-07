package com.orbone.server.problemset.dto;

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
 * POST /groups/{groupId}/problem-sets/{problemSetId}/problems
 * (문제집에 문제 추가) 요청 DTO.
 *
 * 수정(ProblemSetUpdateRequest)과 다르게 기존 문제 목록은 그대로 두고 요청받은 문제만 추가한다.
 * 요청에 이미 문제집에 포함된 문제 id가 있으면 전체 요청을 거부한다.
 *
 * 추가 요청자는 access_token Cookie의 인증 principal로 결정하며, 현재 그룹 멤버인지 확인하는 데
 * 사용한다 (ID 위조 방지를 위해 body에서 제거함).
 */
@Schema(description = "문제집에 문제 추가 요청. problems와 problemIds 중 비어 있지 않은 목록 하나만 사용한다.")
public record ProblemSetAddProblemsRequest(
    @Valid
        @Schema(
            description = "기존 전역 문제를 provider와 externalProblemId로 조회하는 레거시 목록",
            deprecated = true)
        List<ProblemRequest> problems,
    @Schema(description = "추가할 기존 전역 문제 UUID 목록") List<@NotNull UUID> problemIds) {
  @JsonCreator
  public ProblemSetAddProblemsRequest(
      @JsonProperty("problems") List<ProblemRequest> problems,
      @JsonProperty("problemIds") List<UUID> problemIds) {
    this.problems = problems;
    this.problemIds = problemIds;
  }

  public ProblemSetAddProblemsRequest(List<UUID> problemIds) {
    this(null, problemIds);
  }

  @AssertTrue(message = "추가할 문제는 최소 1개 이상이어야 합니다.")
  @JsonIgnore
  @Schema(hidden = true)
  public boolean isProblemInputPresent() {
    return (problems != null && !problems.isEmpty())
        || (problemIds != null && !problemIds.isEmpty());
  }

  @AssertTrue(message = "problems와 problemIds는 함께 사용할 수 없습니다.")
  @JsonIgnore
  @Schema(hidden = true)
  public boolean isSingleProblemInputFormat() {
    return problems == null || problems.isEmpty() || problemIds == null || problemIds.isEmpty();
  }
}
