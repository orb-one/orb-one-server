package com.orbone.server.practice.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.orbone.server.practice.time.PracticeUtcDateTimeDeserializer;
import com.orbone.server.problem.dto.UuidProblemReferenceRequest;
import io.swagger.v3.oas.annotations.media.Schema;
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
 * startDate와 endDate는 필수이며, 서비스 계층에서 "startDate < endDate"이고
 * endDate가 현재 시각보다 이후인지 검증한다
 * (유효하지 않은 기간이면 ErrorCode.PRACTICE_INVALID_END_DATE로 거부).
 *
 * 연습 생성자는 access_token Cookie의 인증 principal로 결정하며, 클라이언트가 임의로
 * 지정할 수 없다 (ID 위조 방지를 위해 body에서 제거함).
 */
@Schema(description = "연습 생성 요청")
public record PracticeCreateRequest(
    @NotBlank(message = "연습 이름은 필수입니다.")
        @Size(max = 100, message = "연습 이름은 100자를 넘을 수 없습니다.")
        @Schema(description = "연습 이름", example = "3주차 DP 특훈")
        String title,
    @NotNull(message = "시작 시각은 필수입니다.")
        @Schema(description = "오프셋이 포함된 ISO-8601 연습 시작 시각", example = "2026-07-20T00:00:00+09:00")
        @JsonDeserialize(using = PracticeUtcDateTimeDeserializer.class)
        LocalDateTime startDate,
    @NotNull(message = "종료 시각은 필수입니다.")
        @Schema(
            description = "오프셋이 포함된 ISO-8601 연습 종료 시각 (시작 시각과 현재 시각보다 이후여야 함)",
            example = "2026-07-28T00:00:00+09:00")
        @JsonDeserialize(using = PracticeUtcDateTimeDeserializer.class)
        LocalDateTime endDate,
    @NotEmpty(message = "문제는 최소 1개 이상이어야 합니다.") @Schema(description = "연습에 포함할 기존 전역 문제 UUID 목록")
        List<@NotNull UUID> problemIds)
    implements UuidProblemReferenceRequest {}
