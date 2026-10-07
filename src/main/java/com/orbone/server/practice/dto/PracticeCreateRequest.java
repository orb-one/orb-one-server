package com.orbone.server.practice.dto;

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
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * POST /groups/{groupId}/practices (연습 생성) 요청 DTO.
 *
 * endDate는 필수이며, 서비스 계층에서 "현재 시각보다 이후인지" 검증한다
 * (과거 시각이면 ErrorCode.PRACTICE_INVALID_END_DATE로 거부).
 *
 * 연습 생성자는 access_token Cookie의 인증 principal로 결정하며, 클라이언트가 임의로
 * 지정할 수 없다 (ID 위조 방지를 위해 body에서 제거함).
 */
@Schema(description = "연습 생성 요청. problems와 problemIds 중 비어 있지 않은 목록 하나만 사용한다.")
public record PracticeCreateRequest(
    @NotBlank(message = "연습 이름은 필수입니다.")
        @Size(max = 100, message = "연습 이름은 100자를 넘을 수 없습니다.")
        @Schema(description = "연습 이름", example = "3주차 DP 특훈")
        String title,
    @NotNull(message = "시작 시각은 필수입니다.")
        @Schema(description = "연습 시작 시각", example = "2026-07-20T00:00:00")
        LocalDateTime startDate,
    @NotNull(message = "종료 시각은 필수입니다.")
        @Schema(description = "연습 종료 시각 (현재 시각보다 이후여야 함)", example = "2026-07-27T23:59:59")
        LocalDateTime endDate,
    @Valid
        @Schema(
            description = "기존 전역 문제를 provider와 externalProblemId로 조회하는 레거시 목록",
            deprecated = true)
        List<ProblemRequest> problems,
    @Schema(description = "연습에 포함할 기존 전역 문제 UUID 목록") List<@NotNull UUID> problemIds) {
  @JsonCreator
  public PracticeCreateRequest(
      @JsonProperty("title") String title,
      @JsonProperty("startDate") LocalDateTime startDate,
      @JsonProperty("endDate") LocalDateTime endDate,
      @JsonProperty("problems") List<ProblemRequest> problems,
      @JsonProperty("problemIds") List<UUID> problemIds) {
    this.title = title;
    this.startDate = startDate;
    this.endDate = endDate;
    this.problems = problems;
    this.problemIds = problemIds;
  }

  public PracticeCreateRequest(
      String title, LocalDateTime startDate, LocalDateTime endDate, List<UUID> problemIds) {
    this(title, startDate, endDate, null, problemIds);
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
