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
 * PUT /groups/{groupId}/problem-sets/{problemSetId} (문제집 수정) 요청 DTO.
 *
 * 이름과 문제 목록을 통째로 교체하는 방식(전체 교체)으로 설계했다.
 * (부분 수정이 아니라, 요청에 담긴 값으로 완전히 덮어쓴다.)
 *
 * requesterId는 "생성한 사람만 수정 가능"한지 확인하기 위한 임시 필드다 (인증 붙기 전까지).
 * 실제 DB 버전에서는 이 값과 문제집의 created_by가 다르면 수정을 거부해야 한다.
 */
@Schema(description = "문제집 수정 요청 (이름/문제 목록 전체 교체, requesterId는 임시 필드)")
public record ProblemSetUpdateRequest(
    @NotBlank(message = "문제집 이름은 필수입니다.")
        @Size(max = 100, message = "문제집 이름은 100자를 넘을 수 없습니다.")
        @Schema(description = "수정할 문제집 이름")
        String name,
    @NotEmpty(message = "문제 id는 최소 1개 이상이어야 합니다.")
        @Schema(description = "수정할 문제 id 목록 (기존 목록을 완전히 대체함)")
        List<UUID> problemIds,
    @NotNull(message = "requesterId는 필수입니다.")
        @Schema(description = "수정을 요청하는 사용자 ID. 추후 인증 붙으면 제거될 임시 필드.")
        UUID requesterId) {
  @JsonCreator
  public ProblemSetUpdateRequest(
      @JsonProperty("name") String name,
      @JsonProperty("problemIds") List<UUID> problemIds,
      @JsonProperty("requesterId") UUID requesterId) {
    this.name = name;
    this.problemIds = problemIds;
    this.requesterId = requesterId;
  }
}
