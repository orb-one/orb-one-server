package com.orbone.server.practice.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.orbone.server.problem.dto.ProblemRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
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
 * creatorId는 access_token Cookie 인증이 붙기 전까지 임시로 body로 받는다 (다른 도메인과 동일 패턴).
 */
@Schema(description = "연습 생성 요청 (임시: creatorId를 직접 전달, 추후 Cookie 인증으로 대체 예정)")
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
    @NotEmpty(message = "문제는 최소 1개 이상이어야 합니다.") @Schema(description = "연습에 포함될 문제 목록")
        List<@Valid ProblemRequest> problems,
    @NotNull(message = "creatorId는 필수입니다.")
        @Schema(description = "연습을 생성하는 사용자 ID. 추후 인증 붙으면 제거될 임시 필드.")
        UUID creatorId) {
  @JsonCreator
  public PracticeCreateRequest(
      @JsonProperty("title") String title,
      @JsonProperty("startDate") LocalDateTime startDate,
      @JsonProperty("endDate") LocalDateTime endDate,
      @JsonProperty("problems") List<@Valid ProblemRequest> problems,
      @JsonProperty("creatorId") UUID creatorId) {
    this.title = title;
    this.startDate = startDate;
    this.endDate = endDate;
    this.problems = problems;
    this.creatorId = creatorId;
  }
}
