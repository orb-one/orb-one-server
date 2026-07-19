package com.orbone.server.group.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * POST /groups (그룹 생성) 요청 DTO.
 *
 * 컬럼정의서 기준 user_group 테이블은 id / name / owner_id / created_at / updated_at 만 가지고 있어
 * description 같은 부가 필드는 넣지 않았다.
 *
 * access_token Cookie 인증은 적용되어 있지만, ownerId는 아직 인증 principal과 연결되지 않아
 * body에서 직접 받는다.
 */
@Schema(description = "그룹 생성 요청 (임시: ownerId를 직접 전달하며 추후 인증 principal로 대체 예정)")
public record GroupCreateRequest(
    @NotBlank(message = "그룹 이름은 필수입니다.")
        @Size(max = 100, message = "그룹 이름은 100자를 넘을 수 없습니다.")
        @Schema(description = "그룹 이름", example = "알고리즘 스터디 1반")
        String name,
    @NotNull(message = "ownerId는 필수입니다.")
        @Schema(
            description = "그룹 소유자로 지정할 사용자 ID. 추후 인증 principal 연동 시 제거될 임시 필드.",
            example = "3f2504e0-4f89-11d3-9a0c-0305e82c3301")
        UUID ownerId) {}
