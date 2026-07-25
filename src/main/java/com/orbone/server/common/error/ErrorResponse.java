package com.orbone.server.common.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

@Schema(description = "공통 오류 응답")
public record ErrorResponse(
    @Schema(description = "애플리케이션 오류 코드", implementation = ErrorCode.class) ErrorCode code,
    @Schema(description = "사용자에게 노출할 일반 오류 메시지", example = "인증에 실패했습니다.") String message,
    @Schema(description = "오류 발생 시각", example = "2026-06-20T12:00:00Z") Instant timestamp,
    @Schema(description = "서버 로그 추적용 요청 ID") String requestId,
    @JsonInclude(JsonInclude.Include.NON_EMPTY) @Schema(description = "필드 검증 오류 목록")
        List<FieldErrorResponse> fieldErrors) {

  public static ErrorResponse from(ErrorCode errorCode) {
    return from(errorCode, List.of());
  }

  public static ErrorResponse from(ErrorCode errorCode, List<FieldErrorResponse> fieldErrors) {
    return new ErrorResponse(
        errorCode, errorCode.message(), Instant.now(), RequestIdContext.getOrCreate(), fieldErrors);
  }
}
