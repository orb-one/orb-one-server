package com.orbone.server.practice.controller;

import com.orbone.server.common.error.ErrorResponse;
import com.orbone.server.common.security.RequireActiveUser;
import com.orbone.server.practice.dto.PracticeAddProblemsRequest;
import com.orbone.server.practice.dto.PracticeAddProblemsResponse;
import com.orbone.server.practice.dto.PracticeCreateRequest;
import com.orbone.server.practice.dto.PracticeCreateResponse;
import com.orbone.server.practice.dto.PracticeDetailResponse;
import com.orbone.server.practice.dto.PracticeSummaryResponse;
import com.orbone.server.practice.dto.PracticeUpdateRequest;
import com.orbone.server.practice.dto.PracticeUpdateResponse;
import com.orbone.server.practice.service.PracticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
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
import org.springframework.web.bind.annotation.RestController;

/**
 * 연습(Practice) 도메인 API 컨트롤러.
 *
 * 현재 범위: 목록 / 상세 조회 / 생성 / 수정(이름·기간만) / 문제 등록 / 삭제.
 *
 *  - GET  /groups/{groupId}/practices                          : 연습 목록 조회
 *  - GET  /groups/{groupId}/practices/{practiceId}             : 연습 상세 조회
 *  - POST /groups/{groupId}/practices                          : 연습 생성
 *  - PUT  /groups/{groupId}/practices/{practiceId}              : 연습 수정 (이름/시작/종료 시각만)
 *  - POST /groups/{groupId}/practices/{practiceId}/problems     : 연습에 문제 등록
 *  - DELETE /groups/{groupId}/practices/{practiceId}            : 연습 삭제
 *
 * SecurityConfig에 따라 모든 API는 유효한 access_token Cookie가 필요하다.
 * 생성자/수정자/등록 요청자 식별은 인증 principal(@AuthenticationPrincipal)로 결정하며,
 * 클라이언트가 다른 사용자의 ID를 body로 지정할 수 없다.
 */
@RestController
@RequestMapping(value = "/groups/{groupId}/practices", produces = MediaType.APPLICATION_JSON_VALUE)
@RequireActiveUser
@Tag(name = "Practice", description = "연습(가상 대회/세션) 관련 API")
@SecurityRequirement(name = "accessCookie")
public class PracticeController {

  private final PracticeService practiceService;

  public PracticeController(PracticeService practiceService) {
    this.practiceService = practiceService;
  }

  @Operation(summary = "연습 목록 조회", description = "현재 그룹 멤버가 연습 목록을 시작 시각 내림차순으로 조회한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "연습 목록 조회 성공",
        content = @Content(schema = @Schema(implementation = PracticeSummaryResponse[].class))),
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
  public ResponseEntity<List<PracticeSummaryResponse>> getPractices(
      @PathVariable UUID groupId, @AuthenticationPrincipal String requesterId) {
    return ResponseEntity.ok(practiceService.getPractices(groupId, UUID.fromString(requesterId)));
  }

  @Operation(summary = "연습 상세 조회", description = "현재 그룹 멤버가 연습 정보와 포함된 문제 목록을 조회한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "연습 상세 조회 성공",
        content = @Content(schema = @Schema(implementation = PracticeDetailResponse.class))),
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
        description = "연습을 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @GetMapping("/{practiceId}")
  public ResponseEntity<PracticeDetailResponse> getPractice(
      @PathVariable UUID groupId,
      @PathVariable UUID practiceId,
      @AuthenticationPrincipal String requesterId) {
    return ResponseEntity.ok(
        practiceService.getPractice(groupId, practiceId, UUID.fromString(requesterId)));
  }

  /**
   * 그룹 안에 새 연습을 생성한다. startDate가 endDate보다 앞서지 않거나 endDate가 현재 시각 이후가 아니면 거부된다.
   * 인증된 사용자가 생성자(created_by)로 저장된다.
   *
   * @param groupId   연습이 속할 그룹의 ID
   * @param creatorId 인증된 연습 생성자 ID
   * @param request   생성 요청 (이름, 시작/종료 시각, 문제 목록)
   * @return 생성된 연습 정보 (201 Created)
   */
  @Operation(summary = "연습 생성", description = "그룹 안에 새 연습을 생성한다. 종료 시각은 시작 시각과 현재 시각보다 이후여야 한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "연습 생성 성공",
        content = @Content(schema = @Schema(implementation = PracticeCreateResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값, 그룹 ID 형식 또는 연습 기간 오류",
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
  public ResponseEntity<PracticeCreateResponse> createPractice(
      @PathVariable UUID groupId,
      @AuthenticationPrincipal String creatorId,
      @Valid @RequestBody PracticeCreateRequest request) {
    PracticeCreateResponse response =
        practiceService.createPractice(groupId, UUID.fromString(creatorId), request);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  /**
   * 연습의 이름과 기간(시작/종료 시각)을 수정한다. 문제 목록은 건드리지 않는다.
   * 현재 그룹 멤버라면 가능하며, 이미 종료된 연습이거나 새 기간이 유효하지 않으면 거부된다.
   *
   * @param groupId     연습이 속한 그룹의 ID
   * @param practiceId  수정할 연습의 ID
   * @param requesterId 인증된 수정 요청자 ID
   * @param request     수정 요청 (이름, 시작/종료 시각)
   * @return 수정된 연습 정보
   */
  @Operation(
      summary = "연습 수정",
      description = "연습의 이름과 기간을 수정한다 (문제 목록은 수정 안 함). 현재 그룹 멤버라면 종료 전에 수정할 수 있다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "연습 수정 성공",
        content = @Content(schema = @Schema(implementation = PracticeUpdateResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값, 경로 ID 형식 또는 연습 기간 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "연습 수정 권한 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "연습 또는 참조한 전역 문제를 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "409",
        description = "종료된 연습",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PutMapping("/{practiceId}")
  public ResponseEntity<PracticeUpdateResponse> updatePractice(
      @PathVariable UUID groupId,
      @PathVariable UUID practiceId,
      @AuthenticationPrincipal String requesterId,
      @Valid @RequestBody PracticeUpdateRequest request) {
    PracticeUpdateResponse response =
        practiceService.updatePractice(groupId, practiceId, UUID.fromString(requesterId), request);
    return ResponseEntity.ok(response);
  }

  /**
   * 연습에 문제를 등록한다 (기존 목록 유지, 새 문제만 추가).
   * 현재 그룹 멤버라면 가능하며, 이미 종료된 연습이거나 중복 문제가 있으면 거부된다.
   *
   * @param groupId     연습이 속한 그룹의 ID
   * @param practiceId  문제를 등록할 연습의 ID
   * @param requesterId 인증된 등록 요청자 ID
   * @param request     등록 요청 (등록할 문제 목록)
   * @return 등록 후 전체 문제 id 목록을 포함한 결과
   */
  @Operation(
      summary = "연습에 문제 등록",
      description = "연습에 문제를 등록한다 (기존 목록 유지, 새 문제만 추가). 현재 그룹 멤버라면 종료 전에 가능하다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "연습 문제 등록 성공",
        content = @Content(schema = @Schema(implementation = PracticeAddProblemsResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값, 경로 ID 형식 또는 요청 내 중복 문제 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "연습 문제 등록 권한 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "연습을 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "409",
        description = "종료된 연습 또는 이미 등록된 문제",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PostMapping("/{practiceId}/problems")
  public ResponseEntity<PracticeAddProblemsResponse> addProblems(
      @PathVariable UUID groupId,
      @PathVariable UUID practiceId,
      @AuthenticationPrincipal String requesterId,
      @Valid @RequestBody PracticeAddProblemsRequest request) {
    PracticeAddProblemsResponse response =
        practiceService.addProblems(groupId, practiceId, UUID.fromString(requesterId), request);
    return ResponseEntity.ok(response);
  }

  @Operation(
      summary = "연습 문제 제거",
      description = "현재 그룹 멤버가 종료 전 연습에서 문제를 제거한다. 연습에는 최소 1개의 문제가 남아야 한다.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "연습 문제 제거 성공"),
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
        description = "연습 또는 포함된 문제를 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "409",
        description = "종료된 연습 또는 최소 문제 수 위반",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @DeleteMapping("/{practiceId}/problems/{problemId}")
  public ResponseEntity<Void> removeProblem(
      @PathVariable UUID groupId,
      @PathVariable UUID practiceId,
      @PathVariable UUID problemId,
      @AuthenticationPrincipal String requesterId) {
    practiceService.removeProblem(groupId, practiceId, problemId, UUID.fromString(requesterId));
    return ResponseEntity.noContent().build();
  }

  /**
   * 연습과 연결된 항목을 삭제한다. 현재 그룹 멤버인 생성자 또는 그룹 OWNER만 삭제할 수 있다.
   * 종료된 연습도 삭제할 수 있으며, 전역 problem 데이터는 유지한다.
   */
  @Operation(
      summary = "연습 삭제",
      description =
          "연습과 연결된 항목을 삭제한다. 현재 그룹 멤버인 생성자 또는 그룹 OWNER만 삭제할 수 있고, 종료된 연습도 삭제 가능하다. 전역 문제 데이터는 유지한다.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "연습 삭제 성공"),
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
        description = "연습 삭제 권한 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "연습을 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @DeleteMapping("/{practiceId}")
  public ResponseEntity<Void> deletePractice(
      @PathVariable UUID groupId,
      @PathVariable UUID practiceId,
      @AuthenticationPrincipal String requesterId) {
    practiceService.deletePractice(groupId, practiceId, UUID.fromString(requesterId));
    return ResponseEntity.noContent().build();
  }
}
