package com.orbone.server.solution.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/** POST /solutions (풀이 등록) 응답 DTO. */
@Schema(description = "풀이 등록 응답")
public record SolutionCreateResponse(@Schema(description = "생성된 풀이 ID") UUID solutionId) {}
