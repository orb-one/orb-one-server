package com.orbone.server.problem.controller;

import com.orbone.server.common.security.RequireAdmin;
import com.orbone.server.problem.dto.AdminProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problem.service.ProblemAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/admin/problems", produces = MediaType.APPLICATION_JSON_VALUE)
@RequireAdmin
@Tag(name = "Admin Problem", description = "전역 관리자용 문제 카탈로그 관리 API")
@SecurityRequirement(name = "accessCookie")
public class AdminProblemController {

  private final ProblemAdminService problemAdminService;

  public AdminProblemController(ProblemAdminService problemAdminService) {
    this.problemAdminService = problemAdminService;
  }

  @Operation(summary = "문제 등록", description = "전역 관리자만 문제 카탈로그에 문제를 등록할 수 있다.")
  @ApiResponses({
    @ApiResponse(responseCode = "201", description = "문제 등록 성공"),
    @ApiResponse(responseCode = "401", description = "인증 실패"),
    @ApiResponse(responseCode = "403", description = "전역 관리자 권한 없음"),
    @ApiResponse(responseCode = "409", description = "동일한 제공자와 문제 번호가 이미 존재함")
  })
  @PostMapping
  public ResponseEntity<ProblemResponse> createProblem(
      @Valid @RequestBody AdminProblemRequest request) {
    ProblemResponse response = problemAdminService.createProblem(request);
    return ResponseEntity.created(URI.create("/problems/" + response.problemId())).body(response);
  }

  @Operation(summary = "문제 수정", description = "전역 관리자만 문제 카탈로그 정보를 전체 수정할 수 있다.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "문제 수정 성공"),
    @ApiResponse(responseCode = "401", description = "인증 실패"),
    @ApiResponse(responseCode = "403", description = "전역 관리자 권한 없음"),
    @ApiResponse(responseCode = "404", description = "문제를 찾을 수 없음")
  })
  @PutMapping("/{problemId}")
  public ResponseEntity<ProblemResponse> updateProblem(
      @PathVariable UUID problemId, @Valid @RequestBody AdminProblemRequest request) {
    return ResponseEntity.ok(problemAdminService.updateProblem(problemId, request));
  }

  @Operation(summary = "문제 삭제", description = "전역 관리자만 문제 카탈로그에서 문제를 삭제할 수 있다.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "문제 삭제 성공"),
    @ApiResponse(responseCode = "401", description = "인증 실패"),
    @ApiResponse(responseCode = "403", description = "전역 관리자 권한 없음"),
    @ApiResponse(responseCode = "404", description = "문제를 찾을 수 없음")
  })
  @DeleteMapping("/{problemId}")
  public ResponseEntity<Void> deleteProblem(@PathVariable UUID problemId) {
    problemAdminService.deleteProblem(problemId);
    return ResponseEntity.noContent().build();
  }
}
