package com.orbone.server.practice.dto;

import com.orbone.server.common.error.ErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/**
 * 연습(Practice) 도메인 전용 에러 응답 DTO.
 * ProblemSetErrorResponse와 동일한 이유로 아직 공통화 전이라 도메인별로 복제해서 만들었다.
 */
@Schema(description = "연습 에러 응답")
public record PracticeErrorResponse(
    @Schema(description = "에러 코드", example = "PRACTICE_NOT_FOUND") String code,
    @Schema(description = "에러 메시지") String message,
    @Schema(description = "에러 발생 시각") LocalDateTime timestamp) {
  public static PracticeErrorResponse from(ErrorCode errorCode) {
    return new PracticeErrorResponse(errorCode.name(), errorCode.message(), LocalDateTime.now());
  }
}
