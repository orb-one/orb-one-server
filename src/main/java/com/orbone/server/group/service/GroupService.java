package com.orbone.server.group.service;

import com.orbone.server.group.dto.GroupCreateRequest;
import com.orbone.server.group.dto.GroupCreateResponse;
import com.orbone.server.group.dto.GroupHomeResponse;
import com.orbone.server.group.dto.GroupJoinResponse;
import com.orbone.server.group.dto.GroupLeaveResponse;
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
}
