package com.orbone.server.solution.dto;

import com.orbone.server.common.validation.Utf8ByteSize;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** PUT /solutions/{solutionId} (풀이 전체 수정) 요청 DTO. */
@Schema(description = "풀이 수정 요청")
public record SolutionUpdateRequest(
    @NotBlank(message = "language는 필수입니다.") @Schema(description = "사용 언어", example = "Java")
        String language,
    @NotBlank(message = "code는 필수입니다.")
        @Utf8ByteSize(max = 32 * 1024)
        @Schema(description = "소스 코드 (UTF-8 기준 최대 32KiB)")
        String code,
    @Schema(description = "정답 여부", example = "true") Boolean isSolved,
    @Schema(description = "임시 저장 여부", example = "false") Boolean isDraft,
    @Schema(description = "메모리 사용량") Integer memoryUsage,
    @Schema(description = "실행 시간") Integer timeElapsed,
    @Schema(description = "풀이 설명") String description) {}
