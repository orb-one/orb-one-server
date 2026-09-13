package com.orbone.server.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.springframework.data.domain.Page;

@Schema(description = "페이지 응답")
public record PageResponse<T>(
    @Schema(description = "현재 페이지의 항목") List<T> items,
    @Schema(description = "현재 페이지 번호(0부터 시작)", example = "0") int page,
    @Schema(description = "요청한 페이지 크기", example = "20") int size,
    @Schema(description = "전체 항목 수", example = "42") long totalCount,
    @Schema(description = "다음 페이지 존재 여부", example = "true") boolean hasNext) {

  public static <T> PageResponse<T> from(Page<T> page) {
    return new PageResponse<>(
        page.getContent(),
        page.getNumber(),
        page.getSize(),
        page.getTotalElements(),
        page.hasNext());
  }
}
