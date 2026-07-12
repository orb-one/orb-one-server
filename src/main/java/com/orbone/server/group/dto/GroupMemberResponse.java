package com.orbone.server.group.dto;

import com.orbone.server.group.GroupRole;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/**
 * 그룹 홈 조회 응답에 포함되는 멤버 1명의 정보.
 *
 * API 명세서(GET /groups/{groupId})의 응답 예시에는 "members":[] 처럼 배열만 명시되어 있고
 * 배열 안의 항목 구조는 아직 확정되어 있지 않다. 화면에서 멤버 목록을 보여주는 데 필요한
 * 최소 정보(사용자 id, 닉네임, 그룹 내 권한)로 우선 구성했으며, 실제 화면/기획 확정 시 수정될 수 있다.
 */
@Schema(description = "그룹 멤버 정보")
public record GroupMemberResponse(

        @Schema(description = "사용자 ID (UUID)", example = "3f2504e0-4f89-11d3-9a0c-0305e82c3301")
        UUID userId,

        @Schema(description = "닉네임", example = "algo_master")
        String nickname,

        @Schema(description = "그룹 내 권한 (MEMBER / ADMIN / OWNER)", example = "OWNER")
        GroupRole role
) {
}
