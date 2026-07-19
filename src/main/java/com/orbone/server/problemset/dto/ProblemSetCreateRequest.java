package com.orbone.server.problemset.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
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
 * creatorId는 access_token Cookie 인증이 붙기 전까지 임시로 body로 받는다 (group 도메인의
 * ownerId와 동일한 패턴). 인증 연동 후에는 이 필드를 제거하고 로그인한 사용자로 대체해야 한다.
 *
 * record의 정식 생성자를 @JsonCreator로 명시했다 (이 프로젝트의 record DTO 공통 컨벤션).
 */
@Schema(description = "문제집 생성 요청 (임시: creatorId를 직접 전달, 추후 Cookie 인증으로 대체 예정)")
public record ProblemSetCreateRequest(
    @NotBlank(message = "문제집 이름은 필수입니다.")
        @Size(max = 100, message = "문제집 이름은 100자를 넘을 수 없습니다.")
        @Schema(description = "문제집 이름", example = "그리디 알고리즘 모음")
        String name,
    @NotEmpty(message = "문제 id는 최소 1개 이상이어야 합니다.") @Schema(description = "문제집에 포함될 문제 id 목록")
        List<UUID> problemIds,
    @NotNull(message = "creatorId는 필수입니다.")
        @Schema(
            description = "문제집을 생성하는 사용자 ID. 추후 인증 붙으면 제거될 임시 필드.",
            example = "3f2504e0-4f89-11d3-9a0c-0305e82c3301")
        UUID creatorId) {
  @JsonCreator
  public ProblemSetCreateRequest(
      @JsonProperty("name") String name,
      @JsonProperty("problemIds") List<UUID> problemIds,
      @JsonProperty("creatorId") UUID creatorId) {
    this.name = name;
    this.problemIds = problemIds;
    this.creatorId = creatorId;
  }
}
