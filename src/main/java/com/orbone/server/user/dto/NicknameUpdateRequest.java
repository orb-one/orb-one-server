package com.orbone.server.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "닉네임 수정 요청")
public record NicknameUpdateRequest(
    @NotBlank(message = "닉네임은 필수입니다.")
        @Size(max = 50, message = "닉네임은 50자를 넘을 수 없습니다.")
        @Schema(description = "새 닉네임", example = "orbone-user")
        String nickname) {}
