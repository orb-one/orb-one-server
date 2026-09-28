package com.orbone.server.problem.dto;

import com.orbone.server.problem.ProblemProvider;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "코딩 문제 정보")
public record ProblemResponse(
    @Schema(description = "서버가 생성한 문제 ID") UUID problemId,
    @Schema(description = "문제 제공자", example = "SWEA") ProblemProvider provider,
    @Schema(description = "제공자 내부 문제 식별자", example = "1204") String externalProblemId,
    @Schema(description = "문제 제목", example = "최빈수 구하기") String name,
    @Schema(description = "문제 원문 URL") String url,
    @Schema(description = "제공자별 원본 난이도 값", example = "GOLD_3", nullable = true) String difficulty) {

  public ProblemResponse(
      UUID problemId, ProblemProvider provider, String externalProblemId, String name, String url) {
    this(problemId, provider, externalProblemId, name, url, null);
  }

  public static ProblemResponse from(ProblemRequest request) {
    return new ProblemResponse(
        UUID.randomUUID(),
        request.provider(),
        request.externalProblemId(),
        request.name(),
        request.url(),
        request.difficulty());
  }
}
