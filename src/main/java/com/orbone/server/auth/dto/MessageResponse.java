package com.orbone.server.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "처리 결과 응답")
public record MessageResponse(
        @Schema(description = "처리 결과 메시지", example = "Login successful")
        String message
) {
}
