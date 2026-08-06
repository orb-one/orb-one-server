package com.orbone.server.problem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.springframework.data.domain.Page;

@Schema(description = "페이지 단위 문제 목록")
public record ProblemListResponse(
    @Schema(description = "문제 목록") List<ProblemResponse> problems,
    @Schema(description = "현재 페이지 번호(0부터 시작)", example = "0") int page,
    @Schema(description = "페이지 크기", example = "20") int size,
    @Schema(description = "전체 문제 수", example = "125") long totalElements,
    @Schema(description = "전체 페이지 수", example = "7") int totalPages) {

  public static ProblemListResponse from(Page<ProblemResponse> problemPage) {
    return new ProblemListResponse(
        problemPage.getContent(),
        problemPage.getNumber(),
        problemPage.getSize(),
        problemPage.getTotalElements(),
        problemPage.getTotalPages());
  }
}
