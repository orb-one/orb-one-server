package com.orbone.server.group.controller;

import com.orbone.server.common.dto.PageResponse;
import com.orbone.server.common.error.ErrorResponse;
import com.orbone.server.common.security.RequireActiveUser;
import com.orbone.server.group.dto.GroupCreateRequest;
import com.orbone.server.group.dto.GroupCreateResponse;
import com.orbone.server.group.dto.GroupHomeResponse;
import com.orbone.server.group.dto.GroupJoinResponse;
import com.orbone.server.group.dto.GroupLeaveResponse;
import com.orbone.server.group.dto.GroupNameUpdateRequest;
import com.orbone.server.group.dto.GroupNameUpdateResponse;
import com.orbone.server.group.dto.GroupOwnershipTransferResponse;
import com.orbone.server.group.dto.GroupSummaryResponse;
import com.orbone.server.group.dto.TransferGroupOwnershipRequest;
import com.orbone.server.group.service.GroupService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 그룹 컨트롤러.
 *
 * <p>그룹 생성·조회·가입·탈퇴와 소유권 이전·멤버 강퇴·폐쇄 API를 제공한다. SecurityConfig에 따라 모든 API는 유효한 access_token Cookie가
 * 필요하다. 사용자 식별 정보는 인증 principal에서만 가져오며, 요청 body 또는 path의 사용자 ID를 신뢰하지 않는다.
 */
@RestController
@RequestMapping(value = "/groups", produces = MediaType.APPLICATION_JSON_VALUE)
@RequireActiveUser
@Tag(name = "Group", description = "그룹 관련 API")
@SecurityRequirement(name = "accessCookie")
public class GroupController {

  private final GroupService groupService;

  public GroupController(GroupService groupService) {
    this.groupService = groupService;
  }

  /**
   * 그룹을 생성한다. 인증된 사용자는 자동으로 해당 그룹의 OWNER가 된다.
   *
   * @param userId 인증된 그룹 생성자 ID
   * @param request 그룹 생성 요청
   * @return 생성된 그룹 정보
   */
  @Operation(
      summary = "그룹 생성",
      description =
          "새 그룹을 생성하고 인증된 사용자를 OWNER로 지정한다. "
              + "db profile에서는 DB에 저장하고, mock profile에서는 요청 값을 바탕으로 응답한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "그룹 생성 성공",
        content = @Content(schema = @Schema(implementation = GroupCreateResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PostMapping
  public ResponseEntity<GroupCreateResponse> createGroup(
      @AuthenticationPrincipal String userId, @Valid @RequestBody GroupCreateRequest request) {
    GroupCreateResponse response = groupService.createGroup(UUID.fromString(userId), request);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @Operation(summary = "그룹 이름 수정", description = "현재 그룹 OWNER가 그룹 이름을 수정한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "그룹 이름 수정 성공",
        content = @Content(schema = @Schema(implementation = GroupNameUpdateResponse.class))),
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
        description = "그룹 OWNER 권한 필요",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "그룹을 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PatchMapping("/{groupId}")
  public ResponseEntity<GroupNameUpdateResponse> updateGroupName(
      @PathVariable UUID groupId,
      @AuthenticationPrincipal String requesterId,
      @Valid @RequestBody GroupNameUpdateRequest request) {
    GroupNameUpdateResponse response =
        groupService.updateGroupName(groupId, UUID.fromString(requesterId), request);
    return ResponseEntity.ok(response);
  }

  /**
   * 전체 그룹 목록을 조회한다. 그룹 등록(가입) 화면에서 이름으로 그룹을 선택할 때 사용한다.
   *
   * <p>db profile에서는 DB를 조회하고, mock profile에서는 고정된 더미 목록을 반환한다.
   *
   * @param userId 인증된 조회 요청자 ID
   * @return 그룹 목록 (groupId, 이름, 소유자 닉네임, 생성 시각, 현재 사용자 멤버 여부)
   */
  @Operation(
      summary = "전체 그룹 조회",
      description = "전체 그룹 목록과 현재 인증 사용자의 그룹별 멤버 여부를 조회한다. 그룹 이름 선택 화면 등에서 사용한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "그룹 목록 조회 성공",
        content = @Content(schema = @Schema(implementation = PageResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @GetMapping
  public ResponseEntity<PageResponse<GroupSummaryResponse>> getAllGroups(
      @AuthenticationPrincipal String userId,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    PageResponse<GroupSummaryResponse> response =
        groupService.getAllGroups(UUID.fromString(userId), page, size);
    return ResponseEntity.ok(response);
  }

  /**
   * 그룹 홈 정보(그룹 이름, 멤버 목록)를 조회한다.
   *
   * <p>db profile에서는 DB를 조회하고, mock profile에서는 요청한 groupId와 고정된 더미 데이터를 반환한다.
   *
   * @param groupId 조회할 그룹의 ID (UUID)
   * @return 그룹 홈 정보
   */
  @Operation(
      summary = "그룹 홈 정보 조회",
      description =
          "현재 그룹 멤버의 그룹 기본 정보와 멤버 목록을 조회한다. " + "OWNER에게는 전체 이메일, MEMBER에게는 마스킹된 이메일을 반환한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "그룹 홈 정보 조회 성공",
        content = @Content(schema = @Schema(implementation = GroupHomeResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "그룹 ID 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "그룹 멤버 권한 필요",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "그룹을 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @GetMapping("/{groupId}")
  public ResponseEntity<GroupHomeResponse> getGroupHome(
      @PathVariable UUID groupId, @AuthenticationPrincipal String requesterId) {
    GroupHomeResponse response = groupService.getGroupHome(groupId, UUID.fromString(requesterId));
    return ResponseEntity.ok(response);
  }

  /**
   * 그룹에 가입한다
   *
   * @param groupId 가입할 그룹의 ID
   * @param userId 인증된 가입 사용자 ID
   * @return 가입 결과
   */
  @Operation(
      summary = "그룹 가입",
      description =
          "인증된 사용자를 그룹의 MEMBER로 가입시킨다. " + "db profile에서는 DB에 저장하고, mock profile에서는 성공 응답을 반환한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "그룹 가입 성공",
        content = @Content(schema = @Schema(implementation = GroupJoinResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값 또는 그룹 ID 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "그룹을 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "409",
        description = "이미 가입한 그룹",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PostMapping("/{groupId}/members")
  public ResponseEntity<GroupJoinResponse> joinGroup(
      @PathVariable UUID groupId, @AuthenticationPrincipal String userId) {
    GroupJoinResponse response = groupService.joinGroup(groupId, UUID.fromString(userId));
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  /**
   * 그룹에서 탈퇴한다
   *
   * <p>인증된 사용자가 그룹에서 탈퇴한다. 그룹 OWNER는 소유권을 이전하거나 그룹을 폐쇄하기 전에는 탈퇴할 수 없다.
   *
   * @param groupId 탈퇴할 그룹의 ID
   * @param userId 인증된 탈퇴 사용자 ID
   * @return 탈퇴 결과
   */
  @Operation(
      summary = "그룹 탈퇴",
      description = "인증된 사용자를 그룹에서 탈퇴시킨다. db profile에서는 DB에서 삭제하고, mock profile에서는 성공 응답을 반환한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "그룹 탈퇴 성공",
        content = @Content(schema = @Schema(implementation = GroupLeaveResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "그룹 또는 사용자 ID 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "409",
        description = "그룹 OWNER는 소유권 이전 또는 그룹 폐쇄 전 탈퇴할 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "그룹 멤버를 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @DeleteMapping("/{groupId}/members/me")
  public ResponseEntity<GroupLeaveResponse> leaveGroup(
      @PathVariable UUID groupId, @AuthenticationPrincipal String userId) {
    GroupLeaveResponse response = groupService.leaveGroup(groupId, UUID.fromString(userId));
    return ResponseEntity.ok(response);
  }

  @Operation(
      summary = "그룹 멤버 강퇴",
      description = "그룹 OWNER가 다른 현재 그룹 멤버를 강퇴한다. 대상이 만든 문제집·연습 등 그룹 콘텐츠는 보존한다.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "그룹 멤버 강퇴 성공"),
    @ApiResponse(
        responseCode = "400",
        description = "경로 ID 형식 오류 또는 OWNER 자신 강퇴 요청",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "그룹 OWNER 권한 필요",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "그룹 또는 대상 멤버를 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @DeleteMapping("/{groupId}/members/{memberId}")
  public ResponseEntity<Void> removeMember(
      @PathVariable UUID groupId,
      @PathVariable UUID memberId,
      @AuthenticationPrincipal String requesterId) {
    groupService.removeMember(groupId, UUID.fromString(requesterId), memberId);
    return ResponseEntity.noContent().build();
  }

  @Operation(
      summary = "그룹 폐쇄",
      description = "현재 그룹 OWNER가 자신만 남은 그룹을 폐쇄한다. 그룹 콘텐츠와 멤버십은 삭제하지만 전역 문제·사용자·풀이 데이터는 유지한다.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "그룹 폐쇄 성공"),
    @ApiResponse(
        responseCode = "400",
        description = "그룹 ID 형식 오류",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "그룹 OWNER 권한 필요",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "그룹을 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "409",
        description = "그룹 OWNER 외 멤버가 남아 있음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @DeleteMapping("/{groupId}")
  public ResponseEntity<Void> closeGroup(
      @PathVariable UUID groupId, @AuthenticationPrincipal String requesterId) {
    groupService.closeGroup(groupId, UUID.fromString(requesterId));
    return ResponseEntity.noContent().build();
  }

  @Operation(summary = "그룹 소유권 이전", description = "현재 그룹 소유자가 현재 멤버에게 소유권을 이전합니다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "그룹 소유권 이전 성공",
        content =
            @Content(schema = @Schema(implementation = GroupOwnershipTransferResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "요청 값 오류 또는 자기 자신에게 이전 요청",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "403",
        description = "현재 그룹 소유자가 아님",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "404",
        description = "그룹 또는 대상 멤버를 찾을 수 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
    @ApiResponse(
        responseCode = "429",
        description = "요청 횟수 제한 초과",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PatchMapping("/{groupId}/owner")
  @RequireActiveUser
  public ResponseEntity<GroupOwnershipTransferResponse> transferOwnership(
      @PathVariable UUID groupId,
      @AuthenticationPrincipal String requesterId,
      @Valid @RequestBody TransferGroupOwnershipRequest request) {
    GroupOwnershipTransferResponse response =
        groupService.transferOwnership(groupId, UUID.fromString(requesterId), request.newOwnerId());
    return ResponseEntity.ok(response);
  }
}
