package com.orbone.server.problemset.dto;

import com.orbone.server.problem.ProblemProvider;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

@Schema(description = "문제집 전체를 대상으로 하는 읽기 전용 추첨 조건")
public record ProblemDrawRequest(
    @NotNull @Min(1) @Max(20) @Schema(description = "추첨할 문제 개수", example = "3") Integer count,
    @Schema(description = "기존 문제 제공자 코드", example = "SWEA") ProblemProvider provider,
    @Schema(description = "provider와 함께 지정하는 카탈로그 난이도", example = "D4") String difficulty,
    @Schema(description = "이미 등록된 문제를 제외할 같은 그룹의 기존 연습 ID") UUID practiceId,
    @Schema(description = "제외할 문제 UUID 목록. 값이 여러 개면 쿼리 키를 반복합니다.")
        List<@NotNull UUID> excludeProblemIds) {

  @AssertTrue(message = "난이도를 지정하려면 문제 제공자도 지정해야 합니다.")
  @Schema(hidden = true)
  public boolean isDifficultyFilterValid() {
    return difficulty == null || (!difficulty.isBlank() && provider != null);
  }
}
