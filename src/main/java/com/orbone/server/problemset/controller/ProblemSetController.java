package com.orbone.server.problemset.controller;

import com.orbone.server.common.dto.PageResponse;
import com.orbone.server.common.error.ErrorResponse;
import com.orbone.server.common.security.RequireActiveUser;
import com.orbone.server.problemset.dto.ProblemSetAddProblemsRequest;
import com.orbone.server.problemset.dto.ProblemSetAddProblemsResponse;
import com.orbone.server.problemset.dto.ProblemSetCreateRequest;
import com.orbone.server.problemset.dto.ProblemSetCreateResponse;
import com.orbone.server.problemset.dto.ProblemSetDetailResponse;
import com.orbone.server.problemset.dto.ProblemSetNamePatchRequest;
import com.orbone.server.problemset.dto.ProblemSetProblemsPatchRequest;
import com.orbone.server.problemset.dto.ProblemSetReplaceProblemRequest;
import com.orbone.server.problemset.dto.ProblemSetReplaceProblemResponse;
import com.orbone.server.problemset.dto.ProblemSetSummaryResponse;
import com.orbone.server.problemset.dto.ProblemSetUpdateRequest;
import com.orbone.server.problemset.dto.ProblemSetUpdateResponse;
import com.orbone.server.problemset.service.ProblemSetService;
import io.swagger.v3.oas.annotations.Operation;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 문제집(ProblemSet) 도메인 API 컨트롤러.
 *
 * <p>현재 범위: 생성 / 전체 수정 / 문제 추가·교체·삭제 / 문제집 삭제 / 목록·상세 조회.
 *
 * <ul>
 *   <li>POST /groups/{groupId}/problem-sets: 문제집 생성
 *   <li>PUT /groups/{groupId}/problem-sets/{problemSetId}: 문제집 수정
 *       (이름/문제 목록 전체 교체)
 *   <li>PATCH /groups/{groupId}/problem-sets/{problemSetId}: 문제집 이름만 수정
 *   <li>POST /groups/{groupId}/problem-sets/{problemSetId}/problems:
 *       기존 문제집에 문제 추가
 *   <li>PATCH /groups/{groupId}/problem-sets/{problemSetId}/problems:
 *       문제 연결 추가·삭제·교체 일괄 반영
 *   <li>PATCH /groups/{groupId}/problem-sets/{problemSetId}/problems/{problemId}:
 *       문제집의 문제 연결 교체
 *   <li>DELETE /groups/{groupId}/problem-sets/{problemSetId}/problems/{problemId}:
 *       문제집의 문제 연결 삭제
 *   <li>DELETE /groups/{groupId}/problem-sets/{problemSetId}: 문제집 삭제
 *   <li>GET /groups/{groupId}/problem-sets: 그룹 내 문제집 목록 조회
 *   <li>GET /groups/{groupId}/problem-sets/{problemSetId}: 문제집 상세 조회
 *       (포함된 문제 전체 목록 포함)
 * </ul>
 *
 * <p>SecurityConfig에 따라 모든 API는 유효한 access_token Cookie가 필요하다.
 * 생성자/수정자/추가 요청자 식별은 인증 principal(@AuthenticationPrincipal)로 결정하며,
 * 클라이언트가 다른 사용자의 ID를 body로 지정할 수 없다.
 */
@RestController
@RequestMapping(
    value = "/groups/{groupId}/problem-sets",
    produces = MediaType.APPLICATION_JSON_VALUE)
@RequireActiveUser
@Tag(name = "ProblemSet", description = "문제집 관련 API")
@SecurityRequirement(name = "accessCookie")
public class ProblemSetController {

  private final ProblemSetService problemSetService;

  public ProblemSetController(ProblemSetService problemSetService) {
    this.problemSetService = problemSetService;
  }

  /**
   * 그룹 안에 새 문제집을 생성한다. 인증된 사용자가 생성자(created_by)로 저장된다.
   *
   * @param groupId 문제집이 속할 그룹의 ID
   * @param creatorId 인증된 문제집 생성자 ID
   * @param request 생성 요청 (이름, 문제 목록)
   * @return 생성된 문제집 정보 (201 Created)
   */
  @Operation(
      summary = "문제집 생성",
      description = "그룹 안에 새 문제집을 생성한다. db profile에서는 DB에 저장하고, mock profile에서는 요청 값을 바탕으로 응답한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "문제집 생성 성공",
        content = @Content(schema = @Schema(implementation = ProblemSetCreateResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값 또는 그룹 ID 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "현재 그룹 멤버가 아님",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "참조한 전역 문제를 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PostMapping
  public ResponseEntity<ProblemSetCreateResponse> createProblemSet(
      @PathVariable UUID groupId,
      @AuthenticationPrincipal String creatorId,
      @Valid @RequestBody ProblemSetCreateRequest request) {
    ProblemSetCreateResponse response =
        problemSetService.createProblemSet(groupId, UUID.fromString(creatorId), request);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  /**
   * 문제집의 이름과 문제 목록을 수정한다 (전체 교체 방식). 현재 그룹 멤버라면 수정할 수 있다.
   *
   * @param groupId      문제집이 속한 그룹의 ID
   * @param problemSetId 수정할 문제집의 ID
   * @param requesterId  인증된 수정 요청자 ID
   * @param request      수정 요청 (이름, 문제 목록)
   * @return 수정된 문제집 정보
   */
  @Operation(
      summary = "문제집 수정",
      description = "문제집의 이름과 문제 목록을 전체 교체 방식으로 수정한다. 현재 그룹 멤버라면 수정할 수 있다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "문제집 수정 성공",
        content = @Content(schema = @Schema(implementation = ProblemSetUpdateResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값 또는 경로 ID 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "문제집 수정 권한 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "문제집 또는 참조한 전역 문제를 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PutMapping("/{problemSetId}")
  public ResponseEntity<ProblemSetUpdateResponse> updateProblemSet(
      @PathVariable UUID groupId,
      @PathVariable UUID problemSetId,
      @AuthenticationPrincipal String requesterId,
      @Valid @RequestBody ProblemSetUpdateRequest request) {
    ProblemSetUpdateResponse response =
        problemSetService.updateProblemSet(
            groupId, problemSetId, UUID.fromString(requesterId), request);
    return ResponseEntity.ok(response);
  }

  @Operation(summary = "문제집 이름 수정", description = "문제 목록은 유지하고 문제집 이름만 수정한다. 현재 그룹 멤버라면 수행할 수 있다.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "문제집 이름 수정 성공"),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값 또는 경로 ID 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "현재 그룹 멤버가 아님",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "문제집 또는 참조한 전역 문제를 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PatchMapping("/{problemSetId}")
  public ResponseEntity<Void> updateProblemSetName(
      @PathVariable UUID groupId,
      @PathVariable UUID problemSetId,
      @AuthenticationPrincipal String requesterId,
      @Valid @RequestBody ProblemSetNamePatchRequest request) {
    problemSetService.updateProblemSetName(
        groupId, problemSetId, UUID.fromString(requesterId), request);
    return ResponseEntity.noContent().build();
  }

  /**
   * 이미 만들어진 문제집에 문제를 추가한다 (기존 목록은 유지, 새 문제만 추가).
   * 현재 그룹 멤버라면 추가할 수 있다.
   *
   * @param groupId      문제집이 속한 그룹의 ID
   * @param problemSetId 문제를 추가할 문제집의 ID
   * @param requesterId  인증된 추가 요청자 ID
   * @param request      추가 요청 (추가할 문제 목록)
   * @return 추가 후 전체 문제 id 목록을 포함한 결과
   */
  @Operation(
      summary = "문제집에 문제 추가",
      description = "기존 문제집에 문제를 추가한다 (기존 목록 유지, 새 문제만 추가). 현재 그룹 멤버라면 추가할 수 있다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "문제집 문제 추가 성공",
        content = @Content(schema = @Schema(implementation = ProblemSetAddProblemsResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값 또는 경로 ID 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "문제집 수정 권한 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "문제집을 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "409",
        description = "이미 문제집에 포함된 문제",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PostMapping("/{problemSetId}/problems")
  public ResponseEntity<ProblemSetAddProblemsResponse> addProblems(
      @PathVariable UUID groupId,
      @PathVariable UUID problemSetId,
      @AuthenticationPrincipal String requesterId,
      @Valid @RequestBody ProblemSetAddProblemsRequest request) {
    ProblemSetAddProblemsResponse response =
        problemSetService.addProblems(groupId, problemSetId, UUID.fromString(requesterId), request);
    return ResponseEntity.ok(response);
  }

  @Operation(
      summary = "문제집 문제 일괄 수정",
      description = "기존 전역 문제 ID를 사용해 문제 연결의 추가·삭제·교체를 모두 검증한 뒤 한 트랜잭션으로 반영한다. 마지막 문제도 삭제할 수 있다.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "문제 연결 일괄 수정 성공"),
    @ApiResponse(
        responseCode = "400",
        description = "작업 없음, 중복·충돌 ID 또는 요청 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "현재 그룹 멤버가 아님",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "문제집, 삭제·교체 원본 연결 또는 전역 대상 문제를 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "409",
        description = "추가·교체 대상 문제가 이미 문제집에 포함됨",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PatchMapping("/{problemSetId}/problems")
  public ResponseEntity<Void> patchProblems(
      @PathVariable UUID groupId,
      @PathVariable UUID problemSetId,
      @AuthenticationPrincipal String requesterId,
      @Valid @RequestBody ProblemSetProblemsPatchRequest request) {
    problemSetService.patchProblems(groupId, problemSetId, UUID.fromString(requesterId), request);
    return ResponseEntity.noContent().build();
  }

  @Operation(
      summary = "문제집 문제 교체",
      description = "문제집의 기존 문제 연결을 다른 전역 문제 연결로 교체한다. 현재 그룹 멤버라면 수행할 수 있으며 전역 문제 정보는 수정하지 않는다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "문제 교체 성공",
        content =
            @Content(schema = @Schema(implementation = ProblemSetReplaceProblemResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값 또는 경로 ID 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "현재 그룹 멤버가 아님",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "문제집, 기존 문제 연결 또는 교체할 전역 문제를 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "409",
        description = "교체할 문제가 이미 문제집에 포함됨",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PatchMapping("/{problemSetId}/problems/{problemId}")
  public ResponseEntity<ProblemSetReplaceProblemResponse> replaceProblem(
      @PathVariable UUID groupId,
      @PathVariable UUID problemSetId,
      @PathVariable UUID problemId,
      @AuthenticationPrincipal String requesterId,
      @Valid @RequestBody ProblemSetReplaceProblemRequest request) {
    ProblemSetReplaceProblemResponse response =
        problemSetService.replaceProblem(
            groupId, problemSetId, problemId, UUID.fromString(requesterId), request);
    return ResponseEntity.ok(response);
  }

  @Operation(
      summary = "문제집 문제 삭제",
      description = "문제집에서 문제 연결 하나를 삭제한다. 현재 그룹 멤버라면 수행할 수 있고 마지막 문제도 삭제할 수 있으며 전역 문제 정보는 유지한다.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "문제 삭제 성공"),
    @ApiResponse(
        responseCode = "400",
        description = "경로 ID 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "현재 그룹 멤버가 아님",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "문제집 또는 포함된 문제를 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @DeleteMapping("/{problemSetId}/problems/{problemId}")
  public ResponseEntity<Void> removeProblem(
      @PathVariable UUID groupId,
      @PathVariable UUID problemSetId,
      @PathVariable UUID problemId,
      @AuthenticationPrincipal String requesterId) {
    problemSetService.removeProblem(groupId, problemSetId, problemId, UUID.fromString(requesterId));
    return ResponseEntity.noContent().build();
  }

  /**
   * 문제집과 포함 항목을 삭제한다. 현재 그룹 멤버인 생성자 또는 그룹 OWNER만 삭제할 수 있다.
   * 전역 problem 데이터는 유지한다.
   */
  @Operation(
      summary = "문제집 삭제",
      description = "문제집과 연결된 항목을 삭제한다. 현재 그룹 멤버인 생성자 또는 그룹 OWNER만 삭제할 수 있으며, 전역 문제 데이터는 유지한다.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "문제집 삭제 성공"),
    @ApiResponse(
        responseCode = "400",
        description = "경로 ID 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "문제집 삭제 권한 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "문제집을 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @DeleteMapping("/{problemSetId}")
  public ResponseEntity<Void> deleteProblemSet(
      @PathVariable UUID groupId,
      @PathVariable UUID problemSetId,
      @AuthenticationPrincipal String requesterId) {
    problemSetService.deleteProblemSet(groupId, problemSetId, UUID.fromString(requesterId));
    return ResponseEntity.noContent().build();
  }

  /**
   * 그룹 안의 문제집 목록을 조회한다 (요약 정보: 이름, 문제 개수 등). 현재 그룹 멤버만
   * 조회할 수 있다.
   *
   * @param groupId  조회할 그룹의 ID
   * @param viewerId 인증된 조회자 ID
   * @return 문제집 요약 목록
   */
  @Operation(
      summary = "그룹 내 문제집 목록 조회",
      description = "그룹 안의 문제집을 요약 정보(이름, 문제 개수 등)로 조회한다. 현재 그룹 멤버만 조회할 수 있다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "문제집 목록 조회 성공",
        content = @Content(schema = @Schema(implementation = PageResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "그룹 멤버가 아님",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @GetMapping
  public ResponseEntity<PageResponse<ProblemSetSummaryResponse>> getProblemSets(
      @PathVariable UUID groupId,
      @AuthenticationPrincipal String viewerId,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    PageResponse<ProblemSetSummaryResponse> response =
        problemSetService.getProblemSets(groupId, UUID.fromString(viewerId), page, size);
    return ResponseEntity.ok(response);
  }

  /**
   * 문제집 상세 정보와 포함된 문제를 페이지 단위로 조회한다. 현재 그룹 멤버만 조회할 수 있다.
   *
   * @param groupId      문제집이 속한 그룹의 ID
   * @param problemSetId 조회할 문제집의 ID
   * @param viewerId     인증된 조회자 ID
   * @return 문제집 상세 정보
   */
  @Operation(
      summary = "문제집 상세 조회",
      description = "문제집의 상세 정보와 포함된 문제를 페이지 단위로 조회한다. 현재 그룹 멤버만 조회할 수 있다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "문제집 상세 조회 성공",
        content = @Content(schema = @Schema(implementation = ProblemSetDetailResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "그룹 멤버가 아님",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "문제집을 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @GetMapping("/{problemSetId}")
  public ResponseEntity<ProblemSetDetailResponse> getProblemSetDetail(
      @PathVariable UUID groupId,
      @PathVariable UUID problemSetId,
      @AuthenticationPrincipal String viewerId,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    ProblemSetDetailResponse response =
        problemSetService.getProblemSetDetail(
            groupId, problemSetId, UUID.fromString(viewerId), page, size);
    return ResponseEntity.ok(response);
  }
}
