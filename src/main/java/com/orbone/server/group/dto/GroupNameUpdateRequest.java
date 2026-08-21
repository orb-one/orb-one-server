package com.orbone.server.group.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** PATCH /groups/{groupId} 그룹 이름 수정 요청 DTO. */
@Schema(description = "그룹 이름 수정 요청")
public record GroupNameUpdateRequest(
    @NotBlank(message = "그룹 이름은 필수입니다.")
        @Size(max = 100, message = "그룹 이름은 100자를 넘을 수 없습니다.")
        @Schema(description = "변경할 그룹 이름", example = "알고리즘 스터디 2반")
        String name) {}
