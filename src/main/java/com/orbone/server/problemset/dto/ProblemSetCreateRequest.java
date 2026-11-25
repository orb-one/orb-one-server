package com.orbone.server.problemset.dto;

import com.orbone.server.problem.dto.UuidProblemReferenceRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/**
 * POST /groups/{groupId}/problem-sets (문제집 생성) 요청 DTO.
 *
 * 문제집 생성자는 access_token Cookie의 인증 principal로 결정하며, 클라이언트가 임의로
 * 지정할 수 없다 (ID 위조 방지를 위해 body에서 제거함).
 */
@Schema(description = "문제집 생성 요청")
public record ProblemSetCreateRequest(
    @NotBlank(message = "문제집 이름은 필수입니다.")
        @Size(max = 100, message = "문제집 이름은 100자를 넘을 수 없습니다.")
        @Schema(description = "문제집 이름", example = "그리디 알고리즘 모음")
        String name,
    @NotEmpty(message = "문제는 최소 1개 이상이어야 합니다.") @Schema(description = "문제집에 포함할 기존 전역 문제 UUID 목록")
        List<@NotNull UUID> problemIds)
    implements UuidProblemReferenceRequest {}
