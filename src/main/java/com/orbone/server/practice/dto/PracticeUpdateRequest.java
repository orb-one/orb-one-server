package com.orbone.server.practice.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/**
 * PUT /groups/{groupId}/practices/{practiceId} (연습 수정) 요청 DTO.
 *
 * 문제집 수정과 달리 문제 목록은 받지 않는다 - 이름/시작/종료 시각만 수정 대상이다.
 * (문제 목록 변경은 별도의 "문제 등록" API에서 처리)
 *
 * 검증 규칙:
 *  - 기존 연습이 이미 종료(현재 시각 > 기존 end_date)된 상태면 수정 자체가 거부된다.
 *  - 새로 요청한 endDate가 현재 시각보다 과거면 거부된다.
 *  - 수정 요청자는 access_token Cookie의 인증 principal로 결정하며, 생성자(created_by)와
 *    다르면 거부된다 (ID 위조 방지를 위해 body에서 제거함).
 */
@Schema(description = "연습 수정 요청 (이름/시작/종료 시각만 수정)")
public record PracticeUpdateRequest(
    @NotBlank(message = "연습 이름은 필수입니다.")
        @Size(max = 100, message = "연습 이름은 100자를 넘을 수 없습니다.")
        @Schema(description = "수정할 연습 이름")
        String title,
    @NotNull(message = "시작 시각은 필수입니다.") @Schema(description = "수정할 시작 시각") LocalDateTime startDate,
    @NotNull(message = "종료 시각은 필수입니다.") @Schema(description = "수정할 종료 시각 (현재 시각보다 이후여야 함)")
        LocalDateTime endDate) {
  @JsonCreator
  public PracticeUpdateRequest(
      @JsonProperty("title") String title,
      @JsonProperty("startDate") LocalDateTime startDate,
      @JsonProperty("endDate") LocalDateTime endDate) {
    this.title = title;
    this.startDate = startDate;
    this.endDate = endDate;
  }
}
