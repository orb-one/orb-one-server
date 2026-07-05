package com.orbone.server.group.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.orbone.server.group.dto.GroupCreateRequest;
import com.orbone.server.group.dto.GroupCreateResponse;
import com.orbone.server.group.dto.GroupHomeResponse;
import com.orbone.server.group.dto.GroupJoinRequest;
import com.orbone.server.group.dto.GroupJoinResponse;
import com.orbone.server.group.dto.GroupLeaveResponse;
import com.orbone.server.group.service.GroupService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * 그룹 컨트롤러.
 *
 *  - GET /groups/{groupId} : 그룹 홈 정보 조회
 *
 * 그룹 생성/가입/멤버 관리 등은 아직 미정
 * 인증(access_token Cookie 검증)은 Security 설정이 붙기 전까지는 별도 처리 없이 열어둔 상태이며,
 * 추후 SecurityConfig에서 인증 필터가 적용되면 이 컨트롤러는 로그인한 사용자만 접근 가능해진다.
 */
@RestController
@RequestMapping("/groups")
@RequiredArgsConstructor
@Tag(name = "Group", description = "그룹 관련 API")
public class GroupController {

    private final GroupService groupService;
    
    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }
    
    /**
     * 그룹을 생성한다. 생성한 사용자는 자동으로 해당 그룹의 OWNER가 된다고 가정한다.
     *
     * 주의: 아직 인증(Cookie) 연동 전이라 요청 body에 ownerId를 직접 받는 임시 방식이다.
     * 추후 access_token Cookie에서 로그인 유저 정보를 꺼내 owner로 지정하도록 바뀔 예정이다.
     *
     * @param request 그룹 생성 요청 (이름, 소유자 id)
     * @return 생성된 그룹 정보
     */
    @Operation(summary = "그룹 생성", description = "새 그룹을 생성하고 생성자를 OWNER로 지정한다. (현재 mock 응답, 명세서에 없어 임의로 계약 정의)")
    @PostMapping
    public ResponseEntity<GroupCreateResponse> createGroup(@Valid @RequestBody GroupCreateRequest request) {
        GroupCreateResponse response = groupService.createGroup(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * 그룹 홈 정보(그룹 이름, 멤버 목록)를 조회한다.
     * DB 미연결 상태(mock profile)에서는 groupId 값과 무관하게 고정된 더미 데이터를 반환한다.
     *
     * @param groupId 조회할 그룹의 ID (UUID)
     * @return 그룹 홈 정보
     */
    @Operation(summary = "그룹 홈 정보 조회", description = "그룹 기본 정보와 멤버 목록을 조회한다. (현재 mock 응답)")
    @GetMapping("/{groupId}")
    public ResponseEntity<GroupHomeResponse> getGroupHome(@PathVariable UUID groupId) {
        GroupHomeResponse response = groupService.getGroupHome(groupId);
        return ResponseEntity.ok(response);
    }
    
    /**
     * 그룹에 가입한다 
     *
     * 주의: 아직 인증(Cookie) 연동 전이라 요청 body에 userId를 직접 받는 임시 방식이다.
     * 추후 access_token Cookie에서 로그인 유저 정보를 꺼내 쓰도록 바뀔 예정이며,
     * 그때는 이 메서드의 파라미터에서 GroupJoinRequest의 userId 대신 인증 principal을 사용해야 한다.
     *
     * @param groupId 가입할 그룹의 ID
     * @param request 가입 요청 (임시: userId 포함)
     * @return 가입 결과
     */
    @Operation(summary = "그룹 가입", description = "사용자를 그룹의 MEMBER로 가입시킨다. (현재 mock 응답, 명세서에 없어 임의로 계약 정의)")
    @PostMapping("/{groupId}/members")
    public ResponseEntity<GroupJoinResponse> joinGroup(
            @PathVariable UUID groupId,
            @Valid @RequestBody GroupJoinRequest request
    ) {
        GroupJoinResponse response = groupService.joinGroup(groupId, request.userId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    /**
     * 그룹에서 탈퇴한다 
     *
     * 주의: 아직 인증(Cookie) 연동 전이라 탈퇴할 userId를 path variable로 직접 받는 임시 방식이다.
     * OWNER 탈퇴 시 위임/그룹 삭제 정책은 아직 정해지지 않아 이번 구현에는 포함하지 않았다.
     *
     * @param groupId 탈퇴할 그룹의 ID
     * @param userId  탈퇴하는 사용자의 ID
     * @return 탈퇴 결과
     */
    @Operation(summary = "그룹 탈퇴", description = "사용자를 그룹에서 탈퇴시킨다. (현재 mock 응답, 명세서에 없어 임의로 계약 정의)")
    @DeleteMapping("/{groupId}/members/{userId}")
    public ResponseEntity<GroupLeaveResponse> leaveGroup(
            @PathVariable UUID groupId,
            @PathVariable UUID userId
    ) {
        GroupLeaveResponse response = groupService.leaveGroup(groupId, userId);
        return ResponseEntity.ok(response);
    }
}
