package com.orbone.server.solution.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.orbone.server.common.validation.Utf8ByteSize;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/**
 * POST /solutions (풀이 등록) 요청 DTO.
 *
 * <p>problemId/language/code는 필수로 받는다 (풀이가 성립하려면 최소한 이 세 가지는 있어야
 * 의미가 있다고 판단함). 나머지(isSolved, isDraft, memoryUsage, timeElapsed, description)는
 * 선택값이며, 컬럼정의서 기준 DB 컬럼 자체도 이 필드들은 NULL을 허용한다.
 *
 * <p>JSON 필드명은 "description"이지만, DB 컬럼명은 "solution"이다 (컬럼정의서 컨벤션).
 * API 계약(원래 명세서)에 description으로 되어 있어 그대로 맞췄다.
 *
 * <p>작성자(user_id)는 access_token Cookie의 인증 principal로 결정하며 body로 받지 않는다.
 */
@Schema(description = "풀이 등록 요청")
public record SolutionCreateRequest(
    @NotNull(message = "problemId는 필수입니다.") @Schema(description = "풀이를 등록할 문제 ID") UUID problemId,
    @NotBlank(message = "language는 필수입니다.") @Schema(description = "사용 언어", example = "Java")
        String language,
    @NotBlank(message = "code는 필수입니다.")
        @Utf8ByteSize(max = 32 * 1024)
        @Schema(description = "소스 코드 (UTF-8 기준 최대 32KiB)")
        String code,
    @Schema(description = "정답 여부 (선택, 기본값 false)", example = "true") Boolean isSolved,
    @Schema(description = "임시 저장 여부 (선택, 기본값 false)", example = "false") Boolean isDraft,
    @Schema(description = "메모리 사용량 (선택, 단위는 프론트/채점 환경에서 정의)") Integer memoryUsage,
    @Schema(description = "실행 시간 (선택, 단위는 프론트/채점 환경에서 정의)") Integer timeElapsed,
    @Schema(description = "풀이 설명 (선택)") String description) {
  @JsonCreator
  public SolutionCreateRequest(
      @JsonProperty("problemId") UUID problemId,
      @JsonProperty("language") String language,
      @JsonProperty("code") String code,
      @JsonProperty("isSolved") Boolean isSolved,
      @JsonProperty("isDraft") Boolean isDraft,
      @JsonProperty("memoryUsage") Integer memoryUsage,
      @JsonProperty("timeElapsed") Integer timeElapsed,
      @JsonProperty("description") String description) {
    this.problemId = problemId;
    this.language = language;
    this.code = code;
    this.isSolved = isSolved;
    this.isDraft = isDraft;
    this.memoryUsage = memoryUsage;
    this.timeElapsed = timeElapsed;
    this.description = description;
  }
}
