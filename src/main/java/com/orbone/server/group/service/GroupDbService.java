package com.orbone.server.group.service;

import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.UserAccountRepository;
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
import com.orbone.server.group.entity.Group;
import com.orbone.server.group.entity.GroupMember;
import com.orbone.server.group.repository.GroupMemberRepository;
import com.orbone.server.group.repository.GroupRepository;
import com.orbone.server.practice.entity.Practice;
import com.orbone.server.practice.repository.PracticeItemRepository;
import com.orbone.server.practice.repository.PracticeRepository;
import com.orbone.server.problemset.entity.ProblemSet;
import com.orbone.server.problemset.repository.ProblemSetItemRepository;
import com.orbone.server.problemset.repository.ProblemSetRepository;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * db profile에서 사용하는 Group 서비스의 실제 구현체.
 * user_group / user_group_member 테이블을 직접 조회/저장한다.
 *
 * GroupMockService와 동일하게 GroupService 인터페이스를 구현하므로,
 * 컨트롤러는 어떤 구현체가 주입되는지 전혀 모른 채로 동작한다.
 * mock <-> db 전환은 실행 시 --spring.profiles.active 값만 바꾸면 된다.
 */
@Service
@Profile("db")
public class GroupDbService implements GroupService {

  private final GroupRepository groupRepository;
  private final GroupMemberRepository groupMemberRepository;
  private final UserAccountRepository userAccountRepository;
  private final ProblemSetRepository problemSetRepository;
  private final ProblemSetItemRepository problemSetItemRepository;
  private final PracticeRepository practiceRepository;
  private final PracticeItemRepository practiceItemRepository;

  public GroupDbService(
      GroupRepository groupRepository,
      GroupMemberRepository groupMemberRepository,
      UserAccountRepository userAccountRepository,
      ProblemSetRepository problemSetRepository,
      ProblemSetItemRepository problemSetItemRepository,
      PracticeRepository practiceRepository,
      PracticeItemRepository practiceItemRepository) {
    this.groupRepository = groupRepository;
    this.groupMemberRepository = groupMemberRepository;
    this.userAccountRepository = userAccountRepository;
    this.problemSetRepository = problemSetRepository;
    this.problemSetItemRepository = problemSetItemRepository;
    this.practiceRepository = practiceRepository;
    this.practiceItemRepository = practiceItemRepository;
  }

  @Override
  @Transactional
  public GroupCreateResponse createGroup(UUID ownerId, GroupCreateRequest request) {
    // 1. user_group에 그룹 생성
    Group group = new Group(request.name(), ownerId);
    groupRepository.save(group);

    // 2. 생성자를 user_group_member에 role=OWNER(2)로 함께 추가한다.
    GroupMember ownerMember = new GroupMember(group.getId(), ownerId, GroupRole.OWNER);
    groupMemberRepository.save(ownerMember);

    return new GroupCreateResponse(
        group.getId(), group.getName(), group.getOwnerId(), group.getCreatedAt());
  }

  @Override
  @Transactional
  public GroupNameUpdateResponse updateGroupName(
      UUID groupId, UUID requesterId, GroupNameUpdateRequest request) {
    Group group = getGroupForMutationOrThrow(groupId);
    validateOwner(group, requesterId);

    group.rename(request.name());

    return new GroupNameUpdateResponse(group.getId(), group.getName());
  }

  @Override
  @Transactional(readOnly = true)
  public List<GroupSummaryResponse> getAllGroups(UUID userId) {
    List<Group> groups = groupRepository.findAll();
    Set<UUID> memberGroupIds =
        groups.isEmpty()
            ? Set.of()
            : Set.copyOf(
                groupMemberRepository.findGroupIdsByUserIdAndGroupIdIn(
                    userId, groups.stream().map(Group::getId).toList()));
    return groups.stream()
        .map(
            group ->
                new GroupSummaryResponse(
                    group.getId(),
                    group.getName(),
                    resolveNickname(group.getOwnerId()),
                    group.getCreatedAt(),
                    memberGroupIds.contains(group.getId())))
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<GroupSummaryResponse> getAllGroups(UUID userId, int page, int size) {
    Page<Group> groups =
        groupRepository.findAll(
            PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
    Set<UUID> memberGroupIds =
        groups.getContent().isEmpty()
            ? Set.of()
            : Set.copyOf(
                groupMemberRepository.findGroupIdsByUserIdAndGroupIdIn(
                    userId, groups.getContent().stream().map(Group::getId).toList()));

    return PageResponse.from(
        groups.map(
            group ->
                new GroupSummaryResponse(
                    group.getId(),
                    group.getName(),
                    resolveNickname(group.getOwnerId()),
                    group.getCreatedAt(),
                    memberGroupIds.contains(group.getId()))));
  }

  @Override
  @Transactional(readOnly = true)
  public GroupHomeResponse getGroupHome(UUID groupId, UUID requesterId) {
    Group group = groupRepository.findById(groupId).orElseThrow(GroupNotFoundException::new);

    if (!groupMemberRepository.existsByGroupIdAndUserId(groupId, requesterId)) {
      throw new GroupMembershipRequiredException();
    }

    List<GroupMember> members = groupMemberRepository.findAllByGroupId(groupId);
    Map<String, UserAccount> accountsById =
        userAccountRepository
            .findAllById(members.stream().map(member -> member.getUserId().toString()).toList())
            .stream()
            .collect(Collectors.toMap(UserAccount::getId, Function.identity()));
    boolean canViewFullEmail = group.getOwnerId().equals(requesterId);

    List<GroupMemberResponse> memberResponses =
        members.stream()
            .map(
                member -> {
                  UserAccount account = accountsById.get(member.getUserId().toString());
                  return new GroupMemberResponse(
                      member.getUserId(),
                      account == null ? member.getUserId().toString() : account.getNickname(),
                      GroupMemberEmailFormatter.format(
                          account == null ? null : account.getUsername(), canViewFullEmail),
                      member.getRole());
                })
            .toList();

    return new GroupHomeResponse(group.getId(), group.getName(), memberResponses);
  }

  @Override
  @Transactional(readOnly = true)
  public List<MyGroupResponse> getMyGroups(UUID userId) {
    return groupMemberRepository.findMyGroupsByUserId(userId);
  }

  @Override
  @Transactional
  public GroupJoinResponse joinGroup(UUID groupId, UUID userId) {
    // 그룹이 실제로 존재하는지 먼저 확인한다.
    // 그룹 폐쇄와 동시에 가입하는 경우를 직렬화한다.
    getGroupForMutationOrThrow(groupId);

    // 이미 가입된 사용자인지 확인한다 (user_group_member의 group_id+user_id UNIQUE 제약과 대응).
    if (groupMemberRepository.existsByGroupIdAndUserId(groupId, userId)) {
      throw new GroupAlreadyJoinedException();
    }

    GroupMember member = new GroupMember(groupId, userId, GroupRole.MEMBER);
    groupMemberRepository.save(member);

    return new GroupJoinResponse(groupId, userId, GroupRole.MEMBER, "그룹 가입이 완료되었습니다.");
  }

  @Override
  @Transactional
  public GroupLeaveResponse leaveGroup(UUID groupId, UUID userId) {
    GroupMember member =
        groupMemberRepository
            .findByGroupIdAndUserId(groupId, userId)
            .orElseThrow(GroupMemberNotFoundException::new);

    if (member.getRole() == GroupRole.OWNER) {
      throw new GroupOwnerCannotLeaveException();
    }

    groupMemberRepository.delete(member);

    return new GroupLeaveResponse(groupId, userId, "그룹에서 탈퇴했습니다.");
  }

  @Override
  @Transactional
  public void removeMember(UUID groupId, UUID requesterId, UUID memberId) {
    Group group = getGroupForMutationOrThrow(groupId);
    validateOwner(group, requesterId);

    if (requesterId.equals(memberId)) {
      throw new InvalidGroupMemberRemovalException();
    }

    GroupMember targetMember = getMemberOrThrow(groupId, memberId);
    groupMemberRepository.delete(targetMember);
  }

  @Override
  @Transactional
  public void closeGroup(UUID groupId, UUID requesterId) {
    Group group = getGroupForMutationOrThrow(groupId);
    validateOwner(group, requesterId);

    List<GroupMember> members = groupMemberRepository.findAllByGroupId(groupId);
    if (members.size() != 1 || !members.get(0).getUserId().equals(requesterId)) {
      throw new GroupNotEmptyException();
    }

    List<Practice> practices = practiceRepository.findAllByGroupId(groupId);
    for (Practice practice : practices) {
      practiceItemRepository.deleteAllByPracticeId(practice.getId());
      practiceRepository.delete(practice);
    }

    List<ProblemSet> problemSets = problemSetRepository.findAllByGroupId(groupId);
    for (ProblemSet problemSet : problemSets) {
      problemSetItemRepository.deleteAllByProblemSetId(problemSet.getId());
      problemSetRepository.delete(problemSet);
    }

    // user_group_member FK는 ON DELETE CASCADE지만, 의도와 삭제 순서를 명확히 하기 위해 직접 삭제한다.
    groupMemberRepository.deleteAll(members);
    groupRepository.delete(group);
  }

  @Override
  @Transactional
  public GroupOwnershipTransferResponse transferOwnership(
      UUID groupId, UUID requesterId, UUID newOwnerId) {
    Group group = getGroupForMutationOrThrow(groupId);
    validateOwner(group, requesterId);

    if (requesterId.equals(newOwnerId)) {
      throw new InvalidGroupOwnershipTransferException();
    }

    GroupMember previousOwner = getMemberOrThrow(groupId, requesterId);
    GroupMember newOwner = getMemberOrThrow(groupId, newOwnerId);

    group.transferOwnership(newOwnerId);
    previousOwner.changeRole(GroupRole.MEMBER);
    newOwner.changeRole(GroupRole.OWNER);

    return new GroupOwnershipTransferResponse(groupId, requesterId, newOwnerId, "그룹 소유권이 이전되었습니다.");
  }

  /** 그룹 변경 작업을 직렬화해 소유권·멤버십 정합성을 보장한다. */
  private Group getGroupForMutationOrThrow(UUID groupId) {
    return groupRepository.findByIdForUpdate(groupId).orElseThrow(GroupNotFoundException::new);
  }

  private void validateOwner(Group group, UUID requesterId) {
    if (!group.getOwnerId().equals(requesterId)) {
      throw new GroupOwnerRequiredException();
    }
  }

  private GroupMember getMemberOrThrow(UUID groupId, UUID userId) {
    return groupMemberRepository
        .findByGroupIdAndUserId(groupId, userId)
        .orElseThrow(GroupMemberNotFoundException::new);
  }

  /**
   * userId로 UserAccount를 조회해서 닉네임을 반환한다.
   * 계정이 조회되지 않으면(탈퇴한 계정 등) userId 문자열을 대신 표시한다.
   */
  private String resolveNickname(UUID userId) {
    return userAccountRepository
        .findById(userId.toString())
        .map(UserAccount::getNickname)
        .orElse(userId.toString());
  }
}
