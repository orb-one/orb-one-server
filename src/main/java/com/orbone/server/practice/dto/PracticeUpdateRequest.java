package com.orbone.server.practice.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.orbone.server.practice.time.PracticeUtcDateTimeDeserializer;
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
 *  - 기존 연습이 이미 종료(현재 시각 >= 기존 end_date)된 상태면 수정 자체가 거부된다.
 *  - 새로 요청한 기간이 startDate < endDate가 아니거나 endDate가 현재 시각 이후가 아니면 거부된다.
 *  - 수정 요청자는 access_token Cookie의 인증 principal로 결정하며, 현재 그룹 멤버가 아니면
 *    거부된다 (ID 위조 방지를 위해 body에서 제거함).
 */
@Schema(description = "연습 수정 요청 (이름/시작/종료 시각만 수정)")
public record PracticeUpdateRequest(
    @NotBlank(message = "연습 이름은 필수입니다.")
        @Size(max = 100, message = "연습 이름은 100자를 넘을 수 없습니다.")
        @Schema(description = "수정할 연습 이름")
        String title,
    @NotNull(message = "시작 시각은 필수입니다.")
        @Schema(description = "오프셋이 포함된 ISO-8601 수정 시작 시각", example = "2026-07-20T00:00:00+09:00")
        @JsonDeserialize(using = PracticeUtcDateTimeDeserializer.class)
        LocalDateTime startDate,
    @NotNull(message = "종료 시각은 필수입니다.")
        @Schema(
            description = "오프셋이 포함된 ISO-8601 수정 종료 시각 (시작 시각과 현재 시각보다 이후여야 함)",
            example = "2026-07-28T00:00:00+09:00")
        @JsonDeserialize(using = PracticeUtcDateTimeDeserializer.class)
        LocalDateTime endDate) {}
