package com.orbone.server.group.dto;

import com.orbone.server.group.GroupRole;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.UUID;

/** 현재 인증된 사용자가 소속된 그룹 목록의 항목이다. */
@Schema(description = "내 소속 그룹 목록 항목")
public record MyGroupResponse(
    @Schema(description = "그룹 ID (UUID)", example = "6f9619ff-8b86-d011-b42d-00c04fc964ff")
        UUID groupId,
    @Schema(description = "그룹 이름", example = "알고리즘 스터디 1반") String name,
    @Schema(description = "현재 사용자의 그룹 역할", example = "MEMBER") GroupRole role,
    @Schema(description = "그룹 생성 시각") LocalDateTime createdAt) {}
