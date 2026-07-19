package com.orbone.server.group.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/**
 * POST /groups/{groupId}/members (그룹 가입) 요청 DTO.
 *
 * access_token Cookie 인증은 적용되어 있지만, 가입할 사용자는 아직 인증 principal과 연결되지 않아 userId를 body에서 직접
 * 받는다.
 */
@Schema(description = "그룹 가입 요청 (임시: userId를 직접 전달하며 추후 인증 principal로 대체 예정)")
public record GroupJoinRequest(
    @NotNull(message = "userId는 필수입니다.")
        @Schema(
            description = "가입할 사용자 ID. 추후 인증 principal 연동 시 제거될 임시 필드.",
            example = "e2a1a2e0-9c1a-4b1e-9a3b-2f6a1c9d5e11")
        UUID userId) {}
