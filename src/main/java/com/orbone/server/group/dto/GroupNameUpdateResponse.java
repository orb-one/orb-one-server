package com.orbone.server.group.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/** PATCH /groups/{groupId} 그룹 이름 수정 응답 DTO. */
@Schema(description = "그룹 이름 수정 응답")
public record GroupNameUpdateResponse(
    @Schema(description = "그룹 ID", example = "6f9619ff-8b86-d011-b42d-00c04fc964ff") UUID groupId,
    @Schema(description = "변경된 그룹 이름", example = "알고리즘 스터디 2반") String name) {}
