package com.orbone.server.problemset.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.orbone.server.problem.dto.ProblemRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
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
 * requesterId는 생성자 확인을 위한 임시 필드이며, db profile에서는 문제집의 created_by와 다르면
 * 수정을 거부한다. 추후 인증 principal로 대체할 예정이다.
 */
@Schema(description = "문제집 수정 요청 (이름/문제 목록 전체 교체, requesterId는 임시 필드)")
public record ProblemSetUpdateRequest(
    @NotBlank(message = "문제집 이름은 필수입니다.")
        @Size(max = 100, message = "문제집 이름은 100자를 넘을 수 없습니다.")
        @Schema(description = "수정할 문제집 이름")
        String name,
    @NotEmpty(message = "문제는 최소 1개 이상이어야 합니다.")
        @Schema(description = "수정할 문제 목록 (기존 목록을 완전히 대체함)")
        List<@Valid ProblemRequest> problems,
    @NotNull(message = "requesterId는 필수입니다.")
        @Schema(description = "수정을 요청하는 사용자 ID. 추후 인증 principal 연동 시 제거될 임시 필드.")
        UUID requesterId) {
  @JsonCreator
  public ProblemSetUpdateRequest(
      @JsonProperty("name") String name,
      @JsonProperty("problems") List<@Valid ProblemRequest> problems,
      @JsonProperty("requesterId") UUID requesterId) {
    this.name = name;
    this.problems = problems;
    this.requesterId = requesterId;
  }
}
