package com.orbone.server.problemset.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.orbone.server.problem.dto.ProblemRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * POST /groups/{groupId}/problem-sets (문제집 생성) 요청 DTO.
 *
 * 문제집 생성자는 access_token Cookie의 인증 principal로 결정하며, 클라이언트가 임의로
 * 지정할 수 없다 (ID 위조 방지를 위해 body에서 제거함).
 *
 * record의 정식 생성자를 @JsonCreator로 명시했다 (이 프로젝트의 record DTO 공통 컨벤션).
 */
@Schema(description = "문제집 생성 요청")
public record ProblemSetCreateRequest(
    @NotBlank(message = "문제집 이름은 필수입니다.")
        @Size(max = 100, message = "문제집 이름은 100자를 넘을 수 없습니다.")
        @Schema(description = "문제집 이름", example = "그리디 알고리즘 모음")
        String name,
    @NotEmpty(message = "문제는 최소 1개 이상이어야 합니다.") @Schema(description = "문제집에 포함될 문제 목록")
        List<@Valid ProblemRequest> problems) {
  @JsonCreator
  public ProblemSetCreateRequest(
      @JsonProperty("name") String name,
      @JsonProperty("problems") List<@Valid ProblemRequest> problems) {
    this.name = name;
    this.problems = problems;
  }
}
