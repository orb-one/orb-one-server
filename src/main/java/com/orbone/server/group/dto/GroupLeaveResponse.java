package com.orbone.server.group.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/**
 * DELETE /groups/{groupId}/members/{userId} (그룹 탈퇴) 응답 DTO.
 */
@Schema(description = "그룹 탈퇴 응답")
public record GroupLeaveResponse(

        @Schema(description = "탈퇴한 그룹 ID", example = "6f9619ff-8b86-d011-b42d-00c04fc964ff")
        UUID groupId,

        @Schema(description = "탈퇴한 사용자 ID", example = "e2a1a2e0-9c1a-4b1e-9a3b-2f6a1c9d5e11")
        UUID userId,

        @Schema(description = "결과 메시지", example = "그룹에서 탈퇴했습니다.")
        String message
) {
}
