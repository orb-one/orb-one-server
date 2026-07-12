package com.orbone.server.group.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

/**
 * GET /groups/{groupId} (그룹 홈 정보 조회) 응답 DTO.
 *
 * API 명세서 Response 예시: {"groupId":"uuid","groupName":"...","members":[]}
 */
@Schema(description = "그룹 홈 정보 조회 응답")
public record GroupHomeResponse(

        @Schema(description = "그룹 ID (UUID)", example = "6f9619ff-8b86-d011-b42d-00c04fc964ff")
        UUID groupId,

        @Schema(description = "그룹 이름", example = "알고리즘 스터디 1반")
        String groupName,

        @Schema(description = "그룹 멤버 목록")
        List<GroupMemberResponse> members
) {
}
