package com.orbone.server.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "CSRF 토큰 정보")
public record CsrfTokenResponse(
    @Schema(description = "CSRF 토큰", example = "2c747ac8-583e-4b9d-9b0b-24aa5dca41bf") String token,
    @Schema(description = "CSRF 토큰을 보낼 HTTP 헤더 이름", example = "X-XSRF-TOKEN") String headerName) {}
