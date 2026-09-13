package com.orbone.server.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "회원가입 요청")
public record RegisterRequest(
    @NotBlank @Email @Schema(description = "로그인 식별자로 사용하는 이메일", example = "user@example.com")
        String email,
    @NotBlank @Size(min = 8) @Schema(description = "8자 이상의 비밀번호", example = "password123!")
        String password,
    @NotBlank @Size(max = 50) @Schema(description = "서비스에서 표시할 닉네임", example = "orbone-user")
        String nickname,
    @Schema(description = "Cloudflare Turnstile 토큰", requiredMode = Schema.RequiredMode.REQUIRED)
        String captchaToken) {}
