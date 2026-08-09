package com.orbone.server.common.error;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "잘못된 요청 필드 정보")
public record FieldErrorResponse(
    @Schema(description = "오류가 발생한 필드", example = "email") String field,
    @Schema(description = "필드 오류 원인", example = "INVALID_FORMAT") String reason) {}
