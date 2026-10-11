package com.orbone.server.solution.controller;

import com.orbone.server.common.error.ErrorResponse;
import com.orbone.server.common.security.RequireActiveUser;
import com.orbone.server.solution.dto.SolutionCreateRequest;
import com.orbone.server.solution.dto.SolutionCreateResponse;
import com.orbone.server.solution.dto.SolutionDetailResponse;
import com.orbone.server.solution.dto.SolutionListResponse;
import com.orbone.server.solution.dto.SolutionUpdateRequest;
import com.orbone.server.solution.service.SolutionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 풀이(Solution) 도메인 API 컨트롤러.
 *
 * <ul>
 *   <li>POST /solutions: 풀이 등록
 *   <li>PUT /solutions/{solutionId}: 작성자 본인의 풀이 수정
 *   <li>GET /solutions?userId=&amp;problemId=: 풀이 목록 조회
 *       (userId 우선 &gt; problemId &gt; 전체)
 *   <li>GET /solutions/{solutionId}: 풀이 상세 조회
 * </ul>
 *
 * <p>SecurityConfig에 따라 모든 API는 유효한 access_token Cookie가 필요하다. 작성자/조회자
 * 식별은 인증 principal(@AuthenticationPrincipal)로 결정한다.
 */
@RestController
@RequestMapping(value = "/solutions", produces = MediaType.APPLICATION_JSON_VALUE)
@RequireActiveUser
@Tag(name = "Solution", description = "풀이 관련 API")
@SecurityRequirement(name = "accessCookie")
public class SolutionController {

  private final SolutionService solutionService;

  public SolutionController(SolutionService solutionService) {
    this.solutionService = solutionService;
  }

  /**
   * 풀이를 등록한다. 작성자는 인증된 사용자로 고정된다.
   *
   * @param authorId 인증된 작성자 ID
   * @param request  등록 요청 (문제 ID, 언어, 코드 등)
   * @return 생성된 풀이 ID (201 Created)
   */
  @Operation(summary = "풀이 등록", description = "소스 코드를 포함한 풀이를 등록한다. 작성자는 인증된 사용자로 자동 지정된다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "풀이 등록 성공",
        content = @Content(schema = @Schema(implementation = SolutionCreateResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "문제를 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PostMapping
  public ResponseEntity<SolutionCreateResponse> createSolution(
      @AuthenticationPrincipal String authorId, @Valid @RequestBody SolutionCreateRequest request) {
    SolutionCreateResponse response = solutionService.createSolution(authorId, request);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @Operation(
      summary = "풀이 수정",
      description = "작성자 본인이 수정 가능 필드를 전체 교체한다. 공개된 풀이는 임시 저장으로 되돌릴 수 없다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "풀이 수정 성공",
        content = @Content(schema = @Schema(implementation = SolutionDetailResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값 또는 풀이 ID 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "다른 사용자의 공개 풀이 수정 시도",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "풀이를 찾을 수 없음 또는 다른 사용자의 임시 저장 풀이",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PutMapping("/{solutionId}")
  public ResponseEntity<SolutionDetailResponse> updateSolution(
      @AuthenticationPrincipal String editorId,
      @PathVariable UUID solutionId,
      @Valid @RequestBody SolutionUpdateRequest request) {
    SolutionDetailResponse response = solutionService.updateSolution(editorId, solutionId, request);
    return ResponseEntity.ok(response);
  }

  @Operation(summary = "풀이 삭제", description = "작성자 본인의 풀이를 즉시 숨기고 5분 뒤 물리 삭제한다.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "풀이 삭제 예약 성공"),
    @ApiResponse(responseCode = "401", description = "인증 실패"),
    @ApiResponse(responseCode = "403", description = "다른 사용자의 공개 풀이 삭제 시도"),
    @ApiResponse(responseCode = "404", description = "풀이를 찾을 수 없음 또는 다른 사용자의 임시 저장 풀이"),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @DeleteMapping("/{solutionId}")
  public ResponseEntity<Void> deleteSolution(
      @AuthenticationPrincipal String deleterId, @PathVariable UUID solutionId) {
    solutionService.deleteSolution(deleterId, solutionId);
    return ResponseEntity.noContent().build();
  }

  @Operation(summary = "풀이 복구", description = "삭제 예약 후 5분 이내에 작성자 본인의 풀이를 복구한다.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "풀이 복구 성공"),
    @ApiResponse(responseCode = "401", description = "인증 실패"),
    @ApiResponse(responseCode = "404", description = "풀이를 찾을 수 없거나 복구 가능 시간이 지남"),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PostMapping("/{solutionId}/restore")
  public ResponseEntity<Void> restoreSolution(
      @AuthenticationPrincipal String restorerId, @PathVariable UUID solutionId) {
    solutionService.restoreSolution(restorerId, solutionId);
    return ResponseEntity.noContent().build();
  }

  /**
   * 풀이 목록을 조회한다.
   *
   * <p>userId가 있으면 그 계정이 작성한 풀이 전체를, userId는 없고 problemId만 있으면 그
   * 문제에 대한 전체 사용자의 풀이를, 둘 다 없으면 전체 풀이(다른 사람 풀이 포함)를
   * 조회한다. 어떤 경우든 다른 사람의 임시 저장 풀이는 제외된다.
   *
   * @param viewerId  인증된 조회자 ID
   * @param userId    조회할 대상 계정 ID (선택)
   * @param problemId 조회할 문제 ID (선택)
   * @return 조회된 풀이 목록
   */
  @Operation(
      summary = "풀이 목록 조회",
      description = "userId > problemId > 전체 순으로 조회한다. 다른 사람의 임시 저장 풀이는 목록에서 제외된다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "풀이 목록 조회 성공",
        content = @Content(schema = @Schema(implementation = SolutionListResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "조회 조건 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @GetMapping
  public ResponseEntity<SolutionListResponse> getSolutions(
      @AuthenticationPrincipal String viewerId,
      @Parameter(description = "조회할 대상 계정 ID (선택)") @RequestParam(required = false) String userId,
      @Parameter(description = "조회할 문제 ID (선택)") @RequestParam(required = false) UUID problemId,
      @Parameter(description = "0부터 시작하는 페이지 번호") @RequestParam(defaultValue = "0") @Min(0)
          int page,
      @Parameter(description = "페이지 크기 (1~100)")
          @RequestParam(defaultValue = "20")
          @Min(1)
          @Max(100)
          int size) {
    SolutionListResponse response =
        solutionService.getSolutions(viewerId, userId, problemId, page, size);
    return ResponseEntity.ok(response);
  }

  /**
   * 풀이 상세 정보(소스 코드, 풀이 설명 등)를 조회한다. 다른 사람의 임시 저장 풀이는 조회할 수
   * 없다.
   *
   * @param viewerId   인증된 조회자 ID
   * @param solutionId 조회할 풀이 ID
   * @return 풀이 상세 정보
   */
  @Operation(summary = "풀이 상세 조회", description = "작성된 소스 코드와 풀이 설명을 조회한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "풀이 상세 조회 성공",
        content = @Content(schema = @Schema(implementation = SolutionDetailResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "풀이 ID 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "풀이를 찾을 수 없음 (또는 다른 사람의 임시 저장 풀이)",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @GetMapping("/{solutionId}")
  public ResponseEntity<SolutionDetailResponse> getSolutionDetail(
      @AuthenticationPrincipal String viewerId, @PathVariable UUID solutionId) {
    SolutionDetailResponse response = solutionService.getSolutionDetail(viewerId, solutionId);
    return ResponseEntity.ok(response);
  }
}
