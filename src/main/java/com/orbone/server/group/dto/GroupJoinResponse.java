package com.orbone.server.group.dto;

import com.orbone.server.group.GroupRole;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/**
 * POST /groups/{groupId}/members (그룹 가입) 응답 DTO.
 */
@Schema(description = "그룹 가입 응답")
public record GroupJoinResponse(

        @Schema(description = "가입한 그룹 ID", example = "6f9619ff-8b86-d011-b42d-00c04fc964ff")
        UUID groupId,

        @Schema(description = "가입한 사용자 ID", example = "e2a1a2e0-9c1a-4b1e-9a3b-2f6a1c9d5e11")
        UUID userId,

        @Schema(description = "가입 시 부여된 권한 (신규 가입자는 항상 MEMBER)", example = "MEMBER")
        GroupRole role,

        @Schema(description = "결과 메시지", example = "그룹 가입이 완료되었습니다.")
        String message
) {
}
