package com.orbone.server.problemset.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.orbone.server.problem.dto.ProblemRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/**
 * POST /groups/{groupId}/problem-sets (문제집 생성) 요청 DTO.
 *
 * 문제집 생성자는 access_token Cookie의 인증 principal로 결정하며, 클라이언트가 임의로
 * 지정할 수 없다 (ID 위조 방지를 위해 body에서 제거함).
 *
 * record의 정식 생성자를 @JsonCreator로 명시했다 (이 프로젝트의 record DTO 공통 컨벤션).
 */
@Schema(description = "문제집 생성 요청. problems와 problemIds 중 비어 있지 않은 목록 하나만 사용한다.")
public record ProblemSetCreateRequest(
    @NotBlank(message = "문제집 이름은 필수입니다.")
        @Size(max = 100, message = "문제집 이름은 100자를 넘을 수 없습니다.")
        @Schema(description = "문제집 이름", example = "그리디 알고리즘 모음")
        String name,
    @Valid
        @Schema(
            description = "기존 전역 문제를 provider와 externalProblemId로 조회하는 레거시 목록",
            deprecated = true)
        List<ProblemRequest> problems,
    @Schema(description = "문제집에 포함할 기존 전역 문제 UUID 목록") List<@NotNull UUID> problemIds) {
  @JsonCreator
  public ProblemSetCreateRequest(
      @JsonProperty("name") String name,
      @JsonProperty("problems") List<ProblemRequest> problems,
      @JsonProperty("problemIds") List<UUID> problemIds) {
    this.name = name;
    this.problems = problems;
    this.problemIds = problemIds;
  }

  public ProblemSetCreateRequest(String name, List<UUID> problemIds) {
    this(name, null, problemIds);
  }

  @AssertTrue(message = "문제는 최소 1개 이상이어야 합니다.")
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
