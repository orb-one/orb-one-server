package com.orbone.server.problem.dto;

import com.orbone.server.problem.ProblemProvider;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "전역 관리자용 문제 카탈로그 등록·수정 정보")
public record AdminProblemRequest(
    @NotNull @Schema(description = "문제 제공자", example = "BOJ") ProblemProvider provider,
    @NotBlank @Size(max = 128) @Schema(description = "제공자 내부 문제 식별자", example = "1000")
        String externalProblemId,
    @NotBlank @Size(max = 100) @Schema(description = "문제 제목", example = "A+B") String name,
    @Size(max = 500)
        @Schema(description = "문제 원문 URL", example = "https://www.acmicpc.net/problem/1000")
        String url,
    @Size(max = 32) @Schema(description = "제공자별 원본 난이도", example = "BRONZE_5") String difficulty) {}
