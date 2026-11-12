package com.orbone.server.group.dto;

import com.orbone.server.group.GroupRole;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/** 그룹 홈 조회 응답에 포함되는 멤버 1명의 정보. */
@Schema(description = "그룹 멤버 정보")
public record GroupMemberResponse(
    @Schema(description = "사용자 ID (UUID)", example = "3f2504e0-4f89-11d3-9a0c-0305e82c3301")
        UUID userId,
    @Schema(description = "닉네임", example = "algo_master") String nickname,
    @Schema(
            description = "요청자가 그룹 OWNER이면 전체 이메일, MEMBER이면 마스킹된 이메일",
            example = "te***@example.com",
            nullable = true)
        String email,
    @Schema(description = "그룹 내 권한 (MEMBER / OWNER)", example = "OWNER") GroupRole role) {}
