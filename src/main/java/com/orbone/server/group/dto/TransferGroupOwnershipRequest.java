package com.orbone.server.group.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

@Schema(description = "그룹 소유권 이전 요청")
public record TransferGroupOwnershipRequest(
    @NotNull(message = "newOwnerId는 필수입니다.")
        @Schema(
            description = "새 그룹 소유자로 지정할 현재 멤버 ID",
            example = "3f2504e0-4f89-11d3-9a0c-0305e82c3301")
        UUID newOwnerId) {}
