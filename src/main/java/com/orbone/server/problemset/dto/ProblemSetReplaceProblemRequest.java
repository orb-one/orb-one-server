package com.orbone.server.problemset.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

@Schema(description = "문제집 문제 교체 요청")
public record ProblemSetReplaceProblemRequest(
    @NotNull @Schema(description = "교체할 전역 문제 ID") UUID replacementProblemId) {}
