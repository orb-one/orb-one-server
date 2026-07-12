package com.orbone.server.group.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * POST /groups (그룹 생성) 응답 DTO.
 */
@Schema(description = "그룹 생성 응답")
public record GroupCreateResponse(

        @Schema(description = "생성된 그룹 ID", example = "6f9619ff-8b86-d011-b42d-00c04fc964ff")
        UUID groupId,

        @Schema(description = "그룹 이름", example = "알고리즘 스터디 1반")
        String name,

        @Schema(description = "소유자(owner) 사용자 ID", example = "3f2504e0-4f89-11d3-9a0c-0305e82c3301")
        UUID ownerId,

        @Schema(description = "생성 시각")
        LocalDateTime createdAt
) {
}
