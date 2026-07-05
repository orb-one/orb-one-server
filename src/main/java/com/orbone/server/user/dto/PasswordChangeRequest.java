package com.orbone.server.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "비밀번호 변경 요청")
public record PasswordChangeRequest(
    @NotBlank @Schema(description = "현재 비밀번호", example = "old-password123!") String currentPassword,
    @NotBlank @Size(min = 8) @Schema(description = "새 비밀번호", example = "new-password123!")
        String newPassword) {}
