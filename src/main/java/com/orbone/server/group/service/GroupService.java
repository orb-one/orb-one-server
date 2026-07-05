package com.orbone.server.group.service;

import java.util.UUID;

import com.orbone.server.group.dto.GroupCreateRequest;
import com.orbone.server.group.dto.GroupCreateResponse;
import com.orbone.server.group.dto.GroupHomeResponse;
import com.orbone.server.group.dto.GroupJoinResponse;
import com.orbone.server.group.dto.GroupLeaveResponse;

/**
 * 그룹 인터페이스.
 *
 */
public interface GroupService {
	
	/**
     * 그룹을 생성한다. 생성한 사용자(ownerId)는 자동으로 해당 그룹의 OWNER 멤버가 된다고 가정한다.
     *
     * @param request 그룹 생성 요청 (이름, 소유자 id)
     * @return 생성된 그룹 정보
     */
    GroupCreateResponse createGroup(GroupCreateRequest request);

    /**
     * 그룹 홈 정보(그룹 기본 정보 + 멤버 목록)를 조회한다.
     *
     * @param groupId 조회할 그룹의 ID
     * @return 그룹 홈 정보
     */
    GroupHomeResponse getGroupHome(UUID groupId);
    
    /**
     * 사용자를 그룹에 가입(MEMBER로 추가)시킨다.
     *
     * DB 연동 전까지는 실제 중복 가입 검증, 그룹 존재 여부 검증 등은 하지 않는다.
     * (DB profile 구현체에서 user_group_member unique 제약을 기준으로 처리할 예정)
     *
     * @param groupId 가입할 그룹의 ID
     * @param userId  가입하는 사용자의 ID
     * @return 가입 결과
     */
    GroupJoinResponse joinGroup(UUID groupId, UUID userId);
    
    /**
     * 사용자를 그룹에서 탈퇴(user_group_member 삭제)시킨다.
     *
     * 실제 구현 시 고려해야 할 정책 (현재는 mock이라 처리하지 않음):
     *  - OWNER가 탈퇴하려는 경우: 다른 멤버에게 소유권을 위임하거나, 마지막 멤버면 그룹 자체를 삭제하는 등의 정책 필요
     *
     * @param groupId 탈퇴할 그룹의 ID
     * @param userId  탈퇴하는 사용자의 ID
     * @return 탈퇴 결과
     */
    GroupLeaveResponse leaveGroup(UUID groupId, UUID userId);
    
}
