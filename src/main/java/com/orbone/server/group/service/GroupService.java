package com.orbone.server.group.service;

import com.orbone.server.group.dto.GroupCreateRequest;
import com.orbone.server.group.dto.GroupCreateResponse;
import com.orbone.server.group.dto.GroupHomeResponse;
import com.orbone.server.group.dto.GroupJoinResponse;
import com.orbone.server.group.dto.GroupLeaveResponse;
import com.orbone.server.group.dto.GroupNameUpdateRequest;
import com.orbone.server.group.dto.GroupNameUpdateResponse;
import com.orbone.server.group.dto.GroupOwnershipTransferResponse;
import com.orbone.server.group.dto.GroupSummaryResponse;
import com.orbone.server.group.dto.MyGroupResponse;
import com.orbone.server.common.dto.PageResponse;
import java.util.List;
import java.util.UUID;

/**
 * 그룹 인터페이스.
 *
 */
public interface GroupService {

  /**
   * 그룹을 생성한다. 인증된 생성자(ownerId)는 자동으로 해당 그룹의 OWNER 멤버가 된다.
   *
   * @param ownerId 인증된 그룹 생성자 ID
   * @param request 그룹 생성 요청
   * @return 생성된 그룹 정보
   */
  GroupCreateResponse createGroup(UUID ownerId, GroupCreateRequest request);

  /** 현재 그룹 OWNER가 그룹 이름을 수정한다. */
  GroupNameUpdateResponse updateGroupName(
      UUID groupId, UUID requesterId, GroupNameUpdateRequest request);

  /**
   * 전체 그룹 목록을 조회한다. 그룹 등록 화면 등에서 이름으로 그룹을 선택할 때 사용한다.
   *
   * @param userId 인증된 조회 요청자 ID
   * @return 그룹 목록 (groupId, 이름, 소유자 닉네임, 생성 시각, 현재 사용자 멤버 여부)
   */
  List<GroupSummaryResponse> getAllGroups(UUID userId);

  PageResponse<GroupSummaryResponse> getAllGroups(UUID userId, int page, int size);

  /**
   * 그룹 홈 정보(그룹 기본 정보 + 멤버 목록)를 조회한다.
   *
   * @param groupId 조회할 그룹의 ID
   * @param requesterId 인증된 조회 요청자 ID
   * @return 그룹 홈 정보
   */
  GroupHomeResponse getGroupHome(UUID groupId, UUID requesterId);

  /** 현재 인증된 사용자가 소속된 그룹을 최신 생성순으로 조회한다. */
  List<MyGroupResponse> getMyGroups(UUID userId);

  /**
   * 사용자를 그룹에 가입(MEMBER로 추가)시킨다.
   *
   * @param groupId 가입할 그룹의 ID
   * @param userId 인증된 가입 사용자 ID
   * @return 가입 결과
   */
  GroupJoinResponse joinGroup(UUID groupId, UUID userId);

  /**
   * 사용자를 그룹에서 탈퇴(user_group_member 삭제)시킨다.
   *
   * 그룹 OWNER는 소유권을 이전하거나 그룹을 폐쇄하기 전에는 탈퇴할 수 없다.
   *
   * @param groupId 탈퇴할 그룹의 ID
   * @param userId 인증된 탈퇴 사용자 ID
   * @return 탈퇴 결과
   */
  GroupLeaveResponse leaveGroup(UUID groupId, UUID userId);

  /**
   * 그룹 OWNER가 다른 현재 그룹 멤버의 멤버십을 강퇴한다.
   * 대상이 만든 그룹 콘텐츠는 보존한다.
   */
  void removeMember(UUID groupId, UUID requesterId, UUID memberId);

  /** 현재 그룹 OWNER가 자신만 남은 그룹을 폐쇄한다. */
  void closeGroup(UUID groupId, UUID requesterId);

  /** 현재 OWNER가 현재 멤버에게 그룹 소유권을 이전한다. */
  GroupOwnershipTransferResponse transferOwnership(UUID groupId, UUID requesterId, UUID newOwnerId);
}
