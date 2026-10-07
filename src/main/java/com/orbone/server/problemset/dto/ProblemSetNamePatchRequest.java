package com.orbone.server.problemset.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** PATCH /groups/{groupId}/problem-sets/{problemSetId} 요청 DTO. */
@Schema(description = "문제집 이름 수정 요청")
public record ProblemSetNamePatchRequest(
    @NotBlank(message = "문제집 이름은 필수입니다.")
        @Size(max = 100, message = "문제집 이름은 100자를 넘을 수 없습니다.")
        @Schema(description = "수정할 문제집 이름", example = "동적 계획법 연습")
        String name) {
  @JsonCreator
  public ProblemSetNamePatchRequest(@JsonProperty("name") String name) {
    this.name = name;
  }
}
