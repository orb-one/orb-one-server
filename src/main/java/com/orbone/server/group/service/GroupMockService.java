package com.orbone.server.group.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import com.orbone.server.group.GroupRole;
import com.orbone.server.group.dto.GroupCreateRequest;
import com.orbone.server.group.dto.GroupCreateResponse;
import com.orbone.server.group.dto.GroupHomeResponse;
import com.orbone.server.group.dto.GroupJoinResponse;
import com.orbone.server.group.dto.GroupLeaveResponse;
import com.orbone.server.group.dto.GroupMemberResponse;

/**
 * mock profile에서 사용하는 Group 서비스 구현체.
 *
 * DB가 아직 연결되지 않았고 프론트도 개발 전이라, groupId 값과 무관하게
 * 항상 동일한 형태의 고정된(mock) 응답을 반환한다.
 * 실제 DB 조회 로직(그룹 존재 여부 검증, 멤버 목록 조회 등)은 DB profile 구현체에서 처리할 예정이다.
 */
@Service
@Profile("mock")
public class GroupMockService implements GroupService {
	
	@Override
    public GroupCreateResponse createGroup(GroupCreateRequest request) {
        // 실제로는 (1) user_group insert, (2) 생성자를 user_group_member에 role=OWNER(2)로 insert
        // 두 단계를 하나의 트랜잭션으로 처리해야 하지만, DB가 없는 mock 단계에서는
        // 새 groupId(UUID)만 발급해서 요청 값을 그대로 담아 응답한다.
        UUID newGroupId = UUID.randomUUID();
        return new GroupCreateResponse(newGroupId, request.name(), request.ownerId(), LocalDateTime.now());
    }

    @Override
    public GroupHomeResponse getGroupHome(UUID groupId) {
        // mock 단계에서는 요청받은 groupId를 그대로 응답에 담아 고정된 더미 데이터를 반환한다.
        List<GroupMemberResponse> mockMembers = List.of(
                new GroupMemberResponse(
                        UUID.fromString("3f2504e0-4f89-11d3-9a0c-0305e82c3301"),
                        "algo_master",
                        GroupRole.OWNER
                ),
                new GroupMemberResponse(
                        UUID.fromString("7c9e6679-7425-40de-944b-e07fc1f90ae7"),
                        "coding_beaver",
                        GroupRole.ADMIN
                ),
                new GroupMemberResponse(
                        UUID.fromString("e2a1a2e0-9c1a-4b1e-9a3b-2f6a1c9d5e11"),
                        "newbie_dev",
                        GroupRole.MEMBER
                )
        );

        return new GroupHomeResponse(groupId, "알고리즘 스터디 1반 (Mock)", mockMembers);
    }
    
    @Override
    public GroupJoinResponse joinGroup(UUID groupId, UUID userId) {
        // 실제로는 여기서 (1) 그룹 존재 여부, (2) 이미 가입된 멤버인지(user_group_member unique 제약)를
        // 확인해야 하지만, DB가 없는 mock 단계에서는 항상 성공한 것처럼 응답한다.
        // 신규 가입자는 컬럼정의서 role=0(일반 사용자)에 해당하는 MEMBER로 고정한다.
        return new GroupJoinResponse(groupId, userId, GroupRole.MEMBER, "그룹 가입이 완료되었습니다.");
    }
    
    
    @Override
    public GroupLeaveResponse leaveGroup(UUID groupId, UUID userId) {
        // 실제로는 (1) 그룹 존재 여부 확인, (2) OWNER 탈퇴 시 정책 처리가 필요하지만,
        // mock 단계에서는 항상 성공한 것처럼 응답한다.
        return new GroupLeaveResponse(groupId, userId, "그룹에서 탈퇴했습니다.");
    }
}
