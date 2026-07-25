package com.orbone.server.group.controller;

import com.orbone.server.common.error.ErrorResponse;
import com.orbone.server.group.dto.GroupCreateRequest;
import com.orbone.server.group.dto.GroupCreateResponse;
import com.orbone.server.group.dto.GroupHomeResponse;
import com.orbone.server.group.dto.GroupJoinRequest;
import com.orbone.server.group.dto.GroupJoinResponse;
import com.orbone.server.group.dto.GroupLeaveResponse;
import com.orbone.server.group.service.GroupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 그룹 컨트롤러.
 *
 * <p>그룹 생성, 홈 조회, 가입 및 탈퇴 API를 제공한다. SecurityConfig에 따라 모든 API는 유효한
 * access_token Cookie가 필요하다. 사용자 식별 정보는 아직 인증 principal과 연결되지 않아
 * 요청 body 또는 path에서 직접 받는다.
 */
@RestController
@RequestMapping("/groups")
@Tag(name = "Group", description = "그룹 관련 API")
@SecurityRequirement(name = "accessCookie")
public class GroupController {

  private final GroupService groupService;

  public GroupController(GroupService groupService) {
    this.groupService = groupService;
  }

  /**
   * 그룹을 생성한다. 생성한 사용자는 자동으로 해당 그룹의 OWNER가 된다고 가정한다.
   *
   * @param request 그룹 생성 요청 (이름, 소유자 id)
   * @return 생성된 그룹 정보
   */
  @Operation(
      summary = "그룹 생성",
      description =
          "새 그룹을 생성하고 요청한 ownerId를 OWNER로 지정한다. "
              + "db profile에서는 DB에 저장하고, mock profile에서는 요청 값을 바탕으로 응답한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "그룹 생성 성공",
        content = @Content(schema = @Schema(implementation = GroupCreateResponse.class))),
    @ApiResponse(responseCode = "400", description = "요청 값 오류"),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PostMapping
  public ResponseEntity<GroupCreateResponse> createGroup(
      @Valid @RequestBody GroupCreateRequest request) {
    // @Valid

    GroupCreateResponse response = groupService.createGroup(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  /**
   * 그룹 홈 정보(그룹 이름, 멤버 목록)를 조회한다.
   *
   * <p>db profile에서는 DB를 조회하고, mock profile에서는 요청한 groupId와 고정된 더미 데이터를 반환한다.
   *
   * @param groupId 조회할 그룹의 ID (UUID)
   * @return 그룹 홈 정보
   */
  @Operation(summary = "그룹 홈 정보 조회", description = "그룹 기본 정보와 멤버 목록을 조회한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "그룹 홈 정보 조회 성공",
        content = @Content(schema = @Schema(implementation = GroupHomeResponse.class))),
    @ApiResponse(responseCode = "400", description = "그룹 ID 형식 오류"),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @GetMapping("/{groupId}")
  public ResponseEntity<GroupHomeResponse> getGroupHome(@PathVariable UUID groupId) {
    GroupHomeResponse response = groupService.getGroupHome(groupId);
    return ResponseEntity.ok(response);
  }

  /**
   * 그룹에 가입한다
   *
   * access_token Cookie 인증은 적용되어 있지만, 사용자 식별은 아직 인증 principal과 연결되지 않아
   * 요청 body에서 userId를 직접 받는다.
   *
   * @param groupId 가입할 그룹의 ID
   * @param request 가입 요청 (임시: userId 포함)
   * @return 가입 결과
   */
  @Operation(
      summary = "그룹 가입",
      description =
          "요청한 userId를 그룹의 MEMBER로 가입시킨다. "
              + "db profile에서는 DB에 저장하고, mock profile에서는 성공 응답을 반환한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "그룹 가입 성공",
        content = @Content(schema = @Schema(implementation = GroupJoinResponse.class))),
    @ApiResponse(responseCode = "400", description = "요청 값 또는 그룹 ID 형식 오류"),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @PostMapping("/{groupId}/members")
  public ResponseEntity<GroupJoinResponse> joinGroup(
      @PathVariable UUID groupId, @Valid @RequestBody GroupJoinRequest request) {
    GroupJoinResponse response = groupService.joinGroup(groupId, request.userId());
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  /**
   * 그룹에서 탈퇴한다
   *
   * access_token Cookie 인증은 적용되어 있지만, 탈퇴할 사용자는 아직 인증 principal과 연결되지 않아
   * path의 userId로 지정한다.
   * OWNER 탈퇴 시 위임/그룹 삭제 정책은 아직 정해지지 않아 이번 구현에는 포함하지 않았다.
   *
   * @param groupId 탈퇴할 그룹의 ID
   * @param userId  탈퇴하는 사용자의 ID
   * @return 탈퇴 결과
   */
  @Operation(
      summary = "그룹 탈퇴",
      description =
          "path로 지정한 사용자를 그룹에서 탈퇴시킨다. db profile에서는 DB에서 삭제하고, mock profile에서는 성공 응답을 반환한다.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "그룹 탈퇴 성공",
        content = @Content(schema = @Schema(implementation = GroupLeaveResponse.class))),
    @ApiResponse(responseCode = "400", description = "그룹 또는 사용자 ID 형식 오류"),
    @ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
  })
  @DeleteMapping("/{groupId}/members/{userId}")
  public ResponseEntity<GroupLeaveResponse> leaveGroup(
      @PathVariable UUID groupId, @PathVariable UUID userId) {
    GroupLeaveResponse response = groupService.leaveGroup(groupId, userId);
    return ResponseEntity.ok(response);
  }
}
