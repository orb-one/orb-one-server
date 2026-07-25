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
 * POST /groups/{groupId}/problem-sets (문제집 생성) 요청 DTO.
 *
 * access_token Cookie 인증은 적용되어 있지만, creatorId는 아직 인증 principal과 연결되지 않아
 * body에서 직접 받는다.
 *
 * record의 정식 생성자를 @JsonCreator로 명시했다 (이 프로젝트의 record DTO 공통 컨벤션).
 */
@Schema(description = "문제집 생성 요청 (임시: creatorId를 직접 전달하며 추후 인증 principal로 대체 예정)")
public record ProblemSetCreateRequest(
    @NotBlank(message = "문제집 이름은 필수입니다.")
        @Size(max = 100, message = "문제집 이름은 100자를 넘을 수 없습니다.")
        @Schema(description = "문제집 이름", example = "그리디 알고리즘 모음")
        String name,
    @NotEmpty(message = "문제는 최소 1개 이상이어야 합니다.") @Schema(description = "문제집에 포함될 문제 목록")
        List<@Valid ProblemRequest> problems,
    @NotNull(message = "creatorId는 필수입니다.")
        @Schema(
            description = "문제집 생성자로 지정할 사용자 ID. 추후 인증 principal 연동 시 제거될 임시 필드.",
            example = "3f2504e0-4f89-11d3-9a0c-0305e82c3301")
        UUID creatorId) {
  @JsonCreator
  public ProblemSetCreateRequest(
      @JsonProperty("name") String name,
      @JsonProperty("problems") List<@Valid ProblemRequest> problems,
      @JsonProperty("creatorId") UUID creatorId) {
    this.name = name;
    this.problems = problems;
    this.creatorId = creatorId;
  }
}
