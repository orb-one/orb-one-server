package com.orbone.server.group.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * GET /groups (전체 그룹 조회) 응답에 포함되는 항목 하나.
 *
 * nickname은 그룹 소유자(owner_id)의 닉네임이다. auth 도메인의 UserAccount를
 * owner_id로 조회해서 채운다.
 */
@Schema(description = "그룹 목록 항목")
public record GroupSummaryResponse(
    @Schema(description = "그룹 ID (UUID)", example = "6f9619ff-8b86-d011-b42d-00c04fc964ff")
        UUID groupId,
    @Schema(description = "그룹 이름", example = "알고리즘 스터디 1반") String name,
    @Schema(description = "그룹 소유자 닉네임", example = "소유자 닉네임") String nickname,
    @Schema(description = "그룹 생성 시각") LocalDateTime createdAt,
    @Schema(description = "현재 인증 사용자의 그룹 멤버 여부", example = "true") boolean isMember) {}
