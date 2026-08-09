package com.orbone.server.group.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "그룹 소유권 이전 결과")
public record GroupOwnershipTransferResponse(
    @Schema(description = "그룹 ID") UUID groupId,
    @Schema(description = "이전 소유자 ID") UUID previousOwnerId,
    @Schema(description = "새 소유자 ID") UUID newOwnerId,
    @Schema(description = "처리 결과 메시지") String message) {}
