package com.orbone.server.problem.dto;

import com.orbone.server.problem.ProblemProvider;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "외부 코딩 문제 등록 정보")
public record ProblemRequest(
    @NotNull @Schema(description = "문제 제공자", example = "SWEA") ProblemProvider provider,
    @NotBlank @Size(max = 128) @Schema(description = "제공자 내부 문제 식별자", example = "1204")
        String externalProblemId,
    @NotBlank @Size(max = 100) @Schema(description = "문제 제목", example = "최빈수 구하기") String name,
    @Size(max = 500)
        @Schema(
            description = "문제 원문 URL",
            example =
                "https://swexpertacademy.com/main/code/problem/problemDetail.do?problemLevel=3&contestProbId=AV13zo1KAAACFAYh")
        String url,
    @NotBlank(message = "문제 난이도는 필수입니다.")
        @Size(max = 32)
        @Schema(
            description = "제공자별 원본 난이도 (예: BOJ BRONZE_5, SWEA D3, LEETCODE EASY)",
            example = "D3",
            requiredMode = Schema.RequiredMode.REQUIRED,
            maxLength = 32)
        String difficulty) {}
