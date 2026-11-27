package com.orbone.server.problemset.controller;

import com.orbone.server.common.error.ErrorResponse;
import com.orbone.server.problemset.dto.ProblemDrawRequest;
import com.orbone.server.problemset.dto.ProblemDrawResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;

/** HTTP and OpenAPI contract for problem draw previews. */
public interface ProblemDrawApi {

  @Operation(
      summary = "문제집 문제 추첨",
      description = "그룹 문제집 전체에서 조건에 맞는 문제를 추첨합니다. 결과는 저장하거나 예약하지 않습니다.",
      responses = {
        @ApiResponse(
            responseCode = "200",
            description = "추첨 성공",
            content = @Content(schema = @Schema(implementation = ProblemDrawResponse.class)),
            headers =
                @Header(
                    name = HttpHeaders.CACHE_CONTROL,
                    schema = @Schema(type = "string", example = "no-store"))),
        @ApiResponse(
            responseCode = "400",
            description = "쿼리 또는 경로 값이 올바르지 않습니다.",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(
            responseCode = "401",
            description = "인증이 필요합니다.",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(
            responseCode = "403",
            description = "현재 그룹 멤버가 아닙니다.",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(
            responseCode = "404",
            description = "해당 그룹의 문제집 또는 연습을 찾을 수 없습니다.",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(
            responseCode = "409",
            description = "연습이 종료됐거나 조건에 맞는 문제가 부족합니다.",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
      })
  @GetMapping(
      value = "/groups/{groupId}/problem-sets/{problemSetId}/problems/draw",
      produces = MediaType.APPLICATION_JSON_VALUE)
  ResponseEntity<ProblemDrawResponse> drawProblems(
      @PathVariable("groupId") UUID groupId,
      @PathVariable("problemSetId") UUID problemSetId,
      @Parameter(hidden = true) @AuthenticationPrincipal String requesterId,
      @Valid @ModelAttribute @ParameterObject ProblemDrawRequest request);

  static ResponseEntity<ProblemDrawResponse> preview(ProblemDrawResponse response) {
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(response);
  }
}
