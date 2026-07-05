package com.orbone.server.auth.dto;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "공통 오류 응답")
public record ErrorResponse(
        @Schema(description = "애플리케이션 오류 코드", example = "INVALID_CREDENTIALS")
        String code,

        @Schema(description = "사용자에게 노출할 일반 오류 메시지", example = "인증에 실패했습니다.")
        String message,

        @Schema(description = "오류 발생 시각", example = "2026-06-20T12:00:00Z")
        Instant timestamp
) {
}
