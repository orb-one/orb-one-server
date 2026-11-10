package com.orbone.server.group.service;

import com.orbone.server.common.dto.PageResponse;
import com.orbone.server.group.GroupRole;
import com.orbone.server.group.dto.GroupCreateRequest;
import com.orbone.server.group.dto.GroupCreateResponse;
import com.orbone.server.group.dto.GroupHomeResponse;
import com.orbone.server.group.dto.GroupJoinResponse;
import com.orbone.server.group.dto.GroupLeaveResponse;
import com.orbone.server.group.dto.GroupMemberResponse;
import com.orbone.server.group.dto.GroupNameUpdateRequest;
import com.orbone.server.group.dto.GroupNameUpdateResponse;
import com.orbone.server.group.dto.GroupOwnershipTransferResponse;
import com.orbone.server.group.dto.GroupSummaryResponse;
import com.orbone.server.group.dto.MyGroupResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

/**
 * mock profile에서 사용하는 Group 서비스 구현체.
 *
 * DB를 사용하지 않고 요청 값 또는 고정된 더미 데이터를 응답한다.
 * 실제 저장과 조회는 db profile의 GroupDbService가 처리한다.
 */
@Service
@Profile("mock")
public class GroupMockService implements GroupService {

  @Override
  public GroupCreateResponse createGroup(UUID ownerId, GroupCreateRequest request) {
    // db profile에서는 그룹과 OWNER 멤버를 하나의 트랜잭션으로 저장한다.
    // mock profile에서는 새 groupId만 발급해 요청 값을 그대로 담아 응답한다.
    UUID newGroupId = UUID.randomUUID();
    return new GroupCreateResponse(newGroupId, request.name(), ownerId, LocalDateTime.now());
  }

  @Override
  public GroupNameUpdateResponse updateGroupName(
      UUID groupId, UUID requesterId, GroupNameUpdateRequest request) {
    // mock은 그룹 상태를 보관하지 않으므로 요청받은 식별자와 이름을 그대로 반환한다.
    return new GroupNameUpdateResponse(groupId, request.name());
  }

  @Override
  public List<GroupSummaryResponse> getAllGroups(UUID userId) {
    // mock 단계에서는 고정된 더미 목록 2개를 반환한다. 첫 번째 그룹은 멤버인 상태를 표현한다.
    return List.of(
        new GroupSummaryResponse(
            UUID.randomUUID(),
            "알고리즘 스터디 1반 (Mock)",
            "소유자 닉네임",
            LocalDateTime.now().minusDays(3),
            true),
        new GroupSummaryResponse(
            UUID.randomUUID(),
            "코딩테스트 준비반 (Mock)",
            "다른 소유자",
            LocalDateTime.now().minusDays(1),
            false));
  }

  @Override
  public PageResponse<GroupSummaryResponse> getAllGroups(UUID userId, int page, int size) {
    List<GroupSummaryResponse> groups = getAllGroups(userId);
    int from = (int) Math.min((long) page * size, groups.size());
    int to = Math.min(from + size, groups.size());
    return PageResponse.from(
        new PageImpl<>(groups.subList(from, to), PageRequest.of(page, size), groups.size()));
  }

  @Override
  public GroupHomeResponse getGroupHome(UUID groupId, UUID requesterId) {
    // mock은 그룹별 멤버십 상태를 보관하지 않아 실제 DB profile의 멤버 권한 검증을 재현할 수 없다.
    // 요청받은 groupId를 그대로 응답에 담아 고정된 더미 데이터를 반환한다.
    UUID ownerId = UUID.fromString("3f2504e0-4f89-11d3-9a0c-0305e82c3301");
    boolean canViewFullEmail = ownerId.equals(requesterId);
    List<GroupMemberResponse> mockMembers =
        List.of(
            new GroupMemberResponse(
                ownerId,
                "algo_master",
                GroupMemberEmailFormatter.format("owner@example.com", canViewFullEmail),
                GroupRole.OWNER),
            new GroupMemberResponse(
                UUID.fromString("7c9e6679-7425-40de-944b-e07fc1f90ae7"),
                "coding_beaver",
                GroupMemberEmailFormatter.format("beaver@example.com", canViewFullEmail),
                GroupRole.MEMBER),
            new GroupMemberResponse(
                UUID.fromString("e2a1a2e0-9c1a-4b1e-9a3b-2f6a1c9d5e11"),
                "newbie_dev",
                GroupMemberEmailFormatter.format("newbie@example.com", canViewFullEmail),
                GroupRole.MEMBER));

    return new GroupHomeResponse(groupId, "알고리즘 스터디 1반 (Mock)", mockMembers);
  }

  @Override
  public List<MyGroupResponse> getMyGroups(UUID userId) {
    return List.of(
        new MyGroupResponse(
            UUID.fromString("e6b5f00d-32e4-4f78-8e6f-3aa4fd272001"),
            "코딩테스트 준비반 (Mock)",
            GroupRole.MEMBER,
            LocalDateTime.now().minusDays(1)),
        new MyGroupResponse(
            UUID.fromString("e6b5f00d-32e4-4f78-8e6f-3aa4fd272002"),
            "알고리즘 스터디 1반 (Mock)",
            GroupRole.OWNER,
            LocalDateTime.now().minusDays(3)));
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
    // mock은 멤버 상태를 보관하지 않으므로 OWNER 여부를 판별할 수 없다.
    // db profile에서는 OWNER의 탈퇴를 차단한다.
    return new GroupLeaveResponse(groupId, userId, "그룹에서 탈퇴했습니다.");
  }

  @Override
  public void removeMember(UUID groupId, UUID requesterId, UUID memberId) {
    // mock은 그룹·멤버 상태를 보관하지 않아 OWNER 또는 대상 멤버 여부를 판별할 수 없다.
    // 다만 OWNER 자신을 강퇴하는 요청은 실제 DB 구현과 동일하게 거부한다.
    if (requesterId.equals(memberId)) {
      throw new InvalidGroupMemberRemovalException();
    }
  }

  @Override
  public void closeGroup(UUID groupId, UUID requesterId) {
    // mock은 그룹·멤버·콘텐츠 상태를 보관하지 않으므로 폐쇄 성공만 표현한다.
  }

  @Override
  public GroupOwnershipTransferResponse transferOwnership(
      UUID groupId, UUID requesterId, UUID newOwnerId) {
    if (requesterId.equals(newOwnerId)) {
      throw new InvalidGroupOwnershipTransferException();
    }
    return new GroupOwnershipTransferResponse(groupId, requesterId, newOwnerId, "그룹 소유권이 이전되었습니다.");
  }
}
