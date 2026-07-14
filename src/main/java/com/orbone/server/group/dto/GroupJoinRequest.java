package com.orbone.server.group.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/**
 * POST /groups/{groupId}/members (그룹 가입) 요청 DTO.
 *
 * 원래는 access_token Cookie로 로그인 유저를 식별해서 가입시켜야 하지만,
 * SecurityConfig에 인증 필터가 아직 붙지 않아 임시로 userId를 body로 받는다.
 * 인증 연동이 완료되면 이 DTO는 삭제하고, 컨트롤러에서 인증 principal로부터
 * userId를 꺼내 서비스에 넘기도록 바꿔야 한다.
 */
@Schema(description = "그룹 가입 요청 (임시: userId를 직접 전달, 추후 Cookie 인증으로 대체 예정)")
public record GroupJoinRequest(
    @NotNull(message = "userId는 필수입니다.")
        @Schema(
            description = "가입할 사용자 ID (UUID). 추후 인증 붙으면 제거될 임시 필드.",
            example = "e2a1a2e0-9c1a-4b1e-9a3b-2f6a1c9d5e11")
        UUID userId) {}
