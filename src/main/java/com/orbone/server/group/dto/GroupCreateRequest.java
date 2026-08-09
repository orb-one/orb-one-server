package com.orbone.server.group.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * POST /groups (그룹 생성) 요청 DTO.
 *
 * 컬럼정의서 기준 user_group 테이블은 id / name / owner_id / created_at / updated_at 만 가지고 있어
 * description 같은 부가 필드는 넣지 않았다.
 *
 * 그룹 소유자는 access_token Cookie의 인증 principal로 결정한다.
 */
@Schema(description = "그룹 생성 요청")
public record GroupCreateRequest(
    @NotBlank(message = "그룹 이름은 필수입니다.")
        @Size(max = 100, message = "그룹 이름은 100자를 넘을 수 없습니다.")
        @Schema(description = "그룹 이름", example = "알고리즘 스터디 1반")
        String name) {}
