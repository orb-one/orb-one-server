package com.orbone.server.user.dto;

import com.orbone.server.auth.entity.UserRole;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "로그인 사용자 정보")
public record UserMeResponse(
    @Schema(description = "사용자 UUID", example = "550e8400-e29b-41d4-a716-446655440000") UUID id,
    @Schema(description = "로그인 식별자로 사용하는 이메일", example = "user@example.com") String email,
    @Schema(description = "닉네임", example = "orbone-user") String nickname,
    @Schema(
            description = "전역 서비스 권한",
            example = "USER",
            allowableValues = {"USER", "ADMIN"})
        UserRole role) {}
