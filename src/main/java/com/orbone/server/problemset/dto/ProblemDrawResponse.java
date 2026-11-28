package com.orbone.server.problemset.dto;

import com.orbone.server.problem.dto.ProblemResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "문제 추첨 미리보기. DB에 저장하거나 문제를 예약하지 않습니다.")
public record ProblemDrawResponse(
    @Schema(description = "요청 개수만큼 중복 없이 추첨한 문제") List<ProblemResponse> items) {}
