package com.orbone.server.problem.controller;

import com.orbone.server.common.error.ErrorResponse;
import com.orbone.server.common.security.RequireActiveUser;
import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problem.dto.ProblemListResponse;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problem.service.ProblemQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/problems", produces = MediaType.APPLICATION_JSON_VALUE)
@RequireActiveUser
@Tag(name = "Problem", description = "문제 카탈로그 조회 API")
@SecurityRequirement(name = "accessCookie")
public class ProblemController {

  private final ProblemQueryService problemQueryService;

  public ProblemController(ProblemQueryService problemQueryService) {
    this.problemQueryService = problemQueryService;
  }

  @Operation(summary = "문제 목록 조회", description = "문제 번호 오름차순으로 페이지 단위 문제 목록을 조회한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "문제 목록 조회 성공",
        content = @Content(schema = @Schema(implementation = ProblemListResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "페이지 값 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @GetMapping
  public ResponseEntity<ProblemListResponse> getProblems(
      @Parameter(description = "문제 제목 또는 제공자별 문제 번호 검색어", example = "1000")
          @RequestParam(required = false)
          String keyword,
      @Parameter(description = "문제 제공자", example = "BOJ") @RequestParam(required = false)
          ProblemProvider provider,
      @Parameter(description = "제공자별 원본 난이도", example = "GOLD_3") @RequestParam(required = false)
          String difficulty,
      @Parameter(description = "조회할 페이지 번호(0부터 시작)", example = "0")
          @RequestParam(defaultValue = "0")
          @Min(0)
          int page,
      @Parameter(description = "페이지 크기", example = "20")
          @RequestParam(defaultValue = "20")
          @Min(1)
          @Max(100)
          int size) {
    return ResponseEntity.ok(
        problemQueryService.getProblems(keyword, provider, difficulty, page, size));
  }

  @Operation(summary = "문제 상세 조회", description = "문제 ID로 제공자·문제 번호·난이도 등 문제 정보를 조회한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "문제 상세 조회 성공",
        content = @Content(schema = @Schema(implementation = ProblemResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "문제 ID 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "문제를 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @GetMapping("/{problemId}")
  public ResponseEntity<ProblemResponse> getProblem(@PathVariable UUID problemId) {
    return ResponseEntity.ok(problemQueryService.getProblem(problemId));
  }
}
