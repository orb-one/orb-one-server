package com.orbone.server.group.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.group.GroupRole;
import com.orbone.server.group.dto.GroupHomeResponse;
import com.orbone.server.group.dto.GroupLeaveResponse;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GroupDbServiceTests {

  @Mock private GroupRepository groupRepository;
  @Mock private GroupMemberRepository groupMemberRepository;
  @Mock private UserAccountRepository userAccountRepository;
  @Mock private ProblemSetRepository problemSetRepository;
  @Mock private ProblemSetItemRepository problemSetItemRepository;
  @Mock private PracticeRepository practiceRepository;
  @Mock private PracticeItemRepository practiceItemRepository;

  @Test
  void updateGroupNameRenamesGroupForOwner() {
    UUID groupId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    Group group = mock(Group.class);
    when(group.getId()).thenReturn(groupId);
    when(group.getOwnerId()).thenReturn(ownerId);
    when(group.getName()).thenReturn("변경된 그룹");
    when(groupRepository.findByIdForUpdate(groupId)).thenReturn(Optional.of(group));

    GroupNameUpdateResponse response =
        service().updateGroupName(groupId, ownerId, new GroupNameUpdateRequest("변경된 그룹"));

    assertThat(response.groupId()).isEqualTo(groupId);
    assertThat(response.name()).isEqualTo("변경된 그룹");
    verify(group).rename("변경된 그룹");
  }

  @Test
  void updateGroupNameRejectsNonOwnerBeforeRenaming() {
    UUID groupId = UUID.randomUUID();
    Group group = mock(Group.class);
    when(group.getOwnerId()).thenReturn(UUID.randomUUID());
    when(groupRepository.findByIdForUpdate(groupId)).thenReturn(Optional.of(group));

    assertThatThrownBy(
            () ->
                service()
                    .updateGroupName(
                        groupId, UUID.randomUUID(), new GroupNameUpdateRequest("변경된 그룹")))
        .isInstanceOf(GroupOwnerRequiredException.class);

    verify(group, never()).rename(any());
  }

  @Test
  void updateGroupNameRejectsMissingGroup() {
    UUID groupId = UUID.randomUUID();
    when(groupRepository.findByIdForUpdate(groupId)).thenReturn(Optional.empty());

    assertThatThrownBy(
            () ->
                service()
                    .updateGroupName(
                        groupId, UUID.randomUUID(), new GroupNameUpdateRequest("변경된 그룹")))
        .isInstanceOf(GroupNotFoundException.class);
  }

  @Test
  void getAllGroupsIncludesMembershipForEachGroupWithSingleMembershipLookup() {
    UUID userId = UUID.randomUUID();
    UUID memberGroupId = UUID.randomUUID();
    UUID nonMemberGroupId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    Group memberGroup = mock(Group.class);
    Group nonMemberGroup = mock(Group.class);
    LocalDateTime createdAt = LocalDateTime.now().minusDays(1);

    when(memberGroup.getId()).thenReturn(memberGroupId);
    when(memberGroup.getName()).thenReturn("가입한 그룹");
    when(memberGroup.getOwnerId()).thenReturn(ownerId);
    when(memberGroup.getCreatedAt()).thenReturn(createdAt);
    when(nonMemberGroup.getId()).thenReturn(nonMemberGroupId);
    when(nonMemberGroup.getName()).thenReturn("가입하지 않은 그룹");
    when(nonMemberGroup.getOwnerId()).thenReturn(ownerId);
    when(nonMemberGroup.getCreatedAt()).thenReturn(createdAt);
    when(groupRepository.findAll()).thenReturn(List.of(memberGroup, nonMemberGroup));
    when(groupMemberRepository.findGroupIdsByUserIdAndGroupIdIn(
            userId, List.of(memberGroupId, nonMemberGroupId)))
        .thenReturn(List.of(memberGroupId));
    when(userAccountRepository.findById(ownerId.toString()))
        .thenReturn(
            Optional.of(
                new com.orbone.server.auth.entity.UserAccount(
                    ownerId.toString(),
                    "owner@example.com",
                    "소유자",
                    "password",
                    createdAt,
                    createdAt)));

    List<GroupSummaryResponse> responses = service().getAllGroups(userId);

    assertThat(responses)
        .extracting(GroupSummaryResponse::groupId, GroupSummaryResponse::isMember)
        .containsExactly(
            org.assertj.core.groups.Tuple.tuple(memberGroupId, true),
            org.assertj.core.groups.Tuple.tuple(nonMemberGroupId, false));
    verify(groupMemberRepository)
        .findGroupIdsByUserIdAndGroupIdIn(userId, List.of(memberGroupId, nonMemberGroupId));
  }

  @Test
  void leaveGroupRejectsOwnerBeforeDeletingMembership() {
    UUID groupId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    GroupMember owner = new GroupMember(groupId, ownerId, GroupRole.OWNER);
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, ownerId))
        .thenReturn(Optional.of(owner));

    assertThatThrownBy(() -> service().leaveGroup(groupId, ownerId))
        .isInstanceOf(GroupOwnerCannotLeaveException.class);
    verify(groupMemberRepository, never()).delete(owner);
  }

  @Test
  void leaveGroupDeletesNonOwnerMembership() {
    UUID groupId = UUID.randomUUID();
    UUID memberId = UUID.randomUUID();
    GroupMember member = new GroupMember(groupId, memberId, GroupRole.MEMBER);
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, memberId))
        .thenReturn(Optional.of(member));

    GroupLeaveResponse response = service().leaveGroup(groupId, memberId);

    assertThat(response.groupId()).isEqualTo(groupId);
    assertThat(response.userId()).isEqualTo(memberId);
    verify(groupMemberRepository).delete(member);
  }

  @Test
  void leaveGroupRejectsMissingMembershipBeforeDeleting() {
    UUID groupId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, userId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().leaveGroup(groupId, userId))
        .isInstanceOf(GroupMemberNotFoundException.class);

    verify(groupMemberRepository, never()).delete(any(GroupMember.class));
  }

  @Test
  void getGroupHomeRejectsMissingGroupBeforeLoadingMembers() {
    UUID groupId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    when(groupRepository.findById(groupId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().getGroupHome(groupId, requesterId))
        .isInstanceOf(GroupNotFoundException.class);

    verify(groupMemberRepository, never()).existsByGroupIdAndUserId(groupId, requesterId);
    verify(groupMemberRepository, never()).findAllByGroupId(groupId);
  }

  @Test
  void getGroupHomeRejectsNonMemberBeforeLoadingMembers() {
    UUID groupId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    when(groupRepository.findById(groupId))
        .thenReturn(Optional.of(new Group("알고리즘 스터디", UUID.randomUUID())));
    when(groupMemberRepository.existsByGroupIdAndUserId(groupId, requesterId)).thenReturn(false);

    assertThatThrownBy(() -> service().getGroupHome(groupId, requesterId))
        .isInstanceOf(GroupMembershipRequiredException.class);

    verify(groupMemberRepository, never()).findAllByGroupId(groupId);
  }

  @Test
  void getGroupHomeReturnsFullMemberEmailsToOwnerWithSingleAccountLookup() {
    UUID groupId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    UUID memberId = UUID.randomUUID();
    Group group = mock(Group.class);
    List<GroupMember> members =
        List.of(
            new GroupMember(groupId, ownerId, GroupRole.OWNER),
            new GroupMember(groupId, memberId, GroupRole.MEMBER));
    List<String> accountIds = List.of(ownerId.toString(), memberId.toString());

    when(group.getId()).thenReturn(groupId);
    when(group.getName()).thenReturn("알고리즘 스터디");
    when(group.getOwnerId()).thenReturn(ownerId);
    when(groupRepository.findById(groupId)).thenReturn(Optional.of(group));
    when(groupMemberRepository.existsByGroupIdAndUserId(groupId, ownerId)).thenReturn(true);
    when(groupMemberRepository.findAllByGroupId(groupId)).thenReturn(members);
    when(userAccountRepository.findAllById(accountIds))
        .thenReturn(
            List.of(
                userAccount(ownerId, "owner@example.com", "소유자"),
                userAccount(memberId, "member@example.com", "멤버")));

    GroupHomeResponse response = service().getGroupHome(groupId, ownerId);

    assertThat(response.members())
        .extracting(member -> member.email())
        .containsExactly("owner@example.com", "member@example.com");
    verify(userAccountRepository).findAllById(accountIds);
    verify(userAccountRepository, never()).findById(any());
  }

  @Test
  void getGroupHomeReturnsMaskedMemberEmailsToMember() {
    UUID groupId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    UUID memberId = UUID.randomUUID();
    Group group = mock(Group.class);
    List<GroupMember> members =
        List.of(
            new GroupMember(groupId, ownerId, GroupRole.OWNER),
            new GroupMember(groupId, memberId, GroupRole.MEMBER));
    List<String> accountIds = List.of(ownerId.toString(), memberId.toString());

    when(group.getId()).thenReturn(groupId);
    when(group.getName()).thenReturn("알고리즘 스터디");
    when(group.getOwnerId()).thenReturn(ownerId);
    when(groupRepository.findById(groupId)).thenReturn(Optional.of(group));
    when(groupMemberRepository.existsByGroupIdAndUserId(groupId, memberId)).thenReturn(true);
    when(groupMemberRepository.findAllByGroupId(groupId)).thenReturn(members);
    when(userAccountRepository.findAllById(accountIds))
        .thenReturn(
            List.of(
                userAccount(ownerId, "owner@example.com", "소유자"),
                userAccount(memberId, "m@example.com", "멤버")));

    GroupHomeResponse response = service().getGroupHome(groupId, memberId);

    assertThat(response.members())
        .extracting(member -> member.email())
        .containsExactly("ow***@example.com", "m***@example.com");
  }

  @Test
  void joinGroupRejectsAlreadyJoinedMemberBeforeSaving() {
    UUID groupId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    when(groupRepository.findByIdForUpdate(groupId))
        .thenReturn(Optional.of(new Group("알고리즘 스터디", UUID.randomUUID())));
    when(groupMemberRepository.existsByGroupIdAndUserId(groupId, userId)).thenReturn(true);

    assertThatThrownBy(() -> service().joinGroup(groupId, userId))
        .isInstanceOf(GroupAlreadyJoinedException.class);

    verify(groupMemberRepository, never()).save(any(GroupMember.class));
  }

  @Test
  void getMyGroupsReturnsRepositoryResultsInLatestCreationOrder() {
    UUID userId = UUID.randomUUID();
    List<MyGroupResponse> responses =
        List.of(
            new MyGroupResponse(
                UUID.randomUUID(), "최근 그룹", GroupRole.MEMBER, LocalDateTime.now().minusDays(1)),
            new MyGroupResponse(
                UUID.randomUUID(), "이전 그룹", GroupRole.OWNER, LocalDateTime.now().minusDays(3)));
    when(groupMemberRepository.findMyGroupsByUserId(userId)).thenReturn(responses);

    List<MyGroupResponse> result = service().getMyGroups(userId);

    assertThat(result).isEqualTo(responses);
    verify(groupMemberRepository).findMyGroupsByUserId(userId);
  }

  @Test
  void transferOwnershipChangesGroupAndMemberRoles() {
    UUID groupId = UUID.randomUUID();
    UUID previousOwnerId = UUID.randomUUID();
    UUID newOwnerId = UUID.randomUUID();
    Group group = new Group("알고리즘 스터디", previousOwnerId);
    GroupMember previousOwner = new GroupMember(groupId, previousOwnerId, GroupRole.OWNER);
    GroupMember newOwner = new GroupMember(groupId, newOwnerId, GroupRole.MEMBER);
    when(groupRepository.findByIdForUpdate(groupId)).thenReturn(Optional.of(group));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, previousOwnerId))
        .thenReturn(Optional.of(previousOwner));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, newOwnerId))
        .thenReturn(Optional.of(newOwner));

    GroupOwnershipTransferResponse response =
        service().transferOwnership(groupId, previousOwnerId, newOwnerId);

    assertThat(response.groupId()).isEqualTo(groupId);
    assertThat(response.previousOwnerId()).isEqualTo(previousOwnerId);
    assertThat(response.newOwnerId()).isEqualTo(newOwnerId);
    assertThat(group.getOwnerId()).isEqualTo(newOwnerId);
    assertThat(previousOwner.getRole()).isEqualTo(GroupRole.MEMBER);
    assertThat(newOwner.getRole()).isEqualTo(GroupRole.OWNER);
  }

  @Test
  void transferOwnershipRejectsNonOwnerRequester() {
    UUID groupId = UUID.randomUUID();
    when(groupRepository.findByIdForUpdate(groupId))
        .thenReturn(Optional.of(new Group("알고리즘 스터디", UUID.randomUUID())));

    assertThatThrownBy(
            () -> service().transferOwnership(groupId, UUID.randomUUID(), UUID.randomUUID()))
        .isInstanceOf(GroupOwnerRequiredException.class);
    verify(groupMemberRepository, never()).findByGroupIdAndUserId(any(), any());
  }

  @Test
  void transferOwnershipRejectsNonMemberTarget() {
    UUID groupId = UUID.randomUUID();
    UUID previousOwnerId = UUID.randomUUID();
    UUID newOwnerId = UUID.randomUUID();
    GroupMember previousOwner = new GroupMember(groupId, previousOwnerId, GroupRole.OWNER);
    when(groupRepository.findByIdForUpdate(groupId))
        .thenReturn(Optional.of(new Group("알고리즘 스터디", previousOwnerId)));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, previousOwnerId))
        .thenReturn(Optional.of(previousOwner));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, newOwnerId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().transferOwnership(groupId, previousOwnerId, newOwnerId))
        .isInstanceOf(GroupMemberNotFoundException.class);
  }

  @Test
  void transferOwnershipRejectsMissingGroup() {
    UUID groupId = UUID.randomUUID();
    when(groupRepository.findByIdForUpdate(groupId)).thenReturn(Optional.empty());

    assertThatThrownBy(
            () -> service().transferOwnership(groupId, UUID.randomUUID(), UUID.randomUUID()))
        .isInstanceOf(GroupNotFoundException.class);
  }

  @Test
  void transferOwnershipRejectsSameOwnerAsTarget() {
    UUID groupId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    when(groupRepository.findByIdForUpdate(groupId))
        .thenReturn(Optional.of(new Group("알고리즘 스터디", ownerId)));

    assertThatThrownBy(() -> service().transferOwnership(groupId, ownerId, ownerId))
        .isInstanceOf(InvalidGroupOwnershipTransferException.class);
    verify(groupMemberRepository, never()).findByGroupIdAndUserId(any(), any());
  }

  @Test
  void removeMemberDeletesOnlyTargetMembershipForOwner() {
    UUID groupId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    UUID memberId = UUID.randomUUID();
    GroupMember targetMember = new GroupMember(groupId, memberId, GroupRole.MEMBER);
    when(groupRepository.findByIdForUpdate(groupId))
        .thenReturn(Optional.of(new Group("알고리즘 스터디", ownerId)));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, memberId))
        .thenReturn(Optional.of(targetMember));

    service().removeMember(groupId, ownerId, memberId);

    verify(groupRepository).findByIdForUpdate(groupId);
    verify(groupMemberRepository).delete(targetMember);
    verifyNoInteractions(userAccountRepository);
  }

  @Test
  void removeMemberAllowsOwnerToRemoveMember() {
    UUID groupId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    UUID memberId = UUID.randomUUID();
    GroupMember targetMember = new GroupMember(groupId, memberId, GroupRole.MEMBER);
    when(groupRepository.findByIdForUpdate(groupId))
        .thenReturn(Optional.of(new Group("알고리즘 스터디", ownerId)));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, memberId))
        .thenReturn(Optional.of(targetMember));

    service().removeMember(groupId, ownerId, memberId);

    verify(groupMemberRepository).delete(targetMember);
  }

  @Test
  void removeMemberRejectsGeneralMemberRequester() {
    UUID groupId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    when(groupRepository.findByIdForUpdate(groupId))
        .thenReturn(Optional.of(new Group("알고리즘 스터디", UUID.randomUUID())));

    assertThatThrownBy(() -> service().removeMember(groupId, requesterId, UUID.randomUUID()))
        .isInstanceOf(GroupOwnerRequiredException.class);

    verify(groupMemberRepository, never()).findByGroupIdAndUserId(any(), any());
    verify(groupMemberRepository, never()).delete(any(GroupMember.class));
  }

  @Test
  void removeMemberRejectsMemberRequester() {
    UUID groupId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    when(groupRepository.findByIdForUpdate(groupId))
        .thenReturn(Optional.of(new Group("알고리즘 스터디", UUID.randomUUID())));

    assertThatThrownBy(() -> service().removeMember(groupId, requesterId, UUID.randomUUID()))
        .isInstanceOf(GroupOwnerRequiredException.class);

    verify(groupMemberRepository, never()).findByGroupIdAndUserId(any(), any());
    verify(groupMemberRepository, never()).delete(any(GroupMember.class));
  }

  @Test
  void removeMemberRejectsOwnerRemovingSelf() {
    UUID groupId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    when(groupRepository.findByIdForUpdate(groupId))
        .thenReturn(Optional.of(new Group("알고리즘 스터디", ownerId)));

    assertThatThrownBy(() -> service().removeMember(groupId, ownerId, ownerId))
        .isInstanceOf(InvalidGroupMemberRemovalException.class);

    verify(groupMemberRepository, never()).findByGroupIdAndUserId(any(), any());
  }

  @Test
  void removeMemberRejectsMissingTargetMember() {
    UUID groupId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    UUID memberId = UUID.randomUUID();
    when(groupRepository.findByIdForUpdate(groupId))
        .thenReturn(Optional.of(new Group("알고리즘 스터디", ownerId)));
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, memberId))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().removeMember(groupId, ownerId, memberId))
        .isInstanceOf(GroupMemberNotFoundException.class);
  }

  @Test
  void removeMemberRejectsMissingGroup() {
    UUID groupId = UUID.randomUUID();
    when(groupRepository.findByIdForUpdate(groupId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().removeMember(groupId, UUID.randomUUID(), UUID.randomUUID()))
        .isInstanceOf(GroupNotFoundException.class);

    verify(groupMemberRepository, never()).findByGroupIdAndUserId(any(), any());
  }

  @Test
  void closeGroupDeletesChildrenMembershipAndGroupInOrderForSoleOwner() {
    UUID groupId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    Group group = new Group("알고리즘 스터디", ownerId);
    GroupMember ownerMember = new GroupMember(groupId, ownerId, GroupRole.OWNER);
    Practice practice =
        new Practice(
            groupId,
            "연습",
            LocalDateTime.now().minusDays(1),
            LocalDateTime.now().plusDays(1),
            ownerId);
    ProblemSet problemSet = new ProblemSet(groupId, "문제집", ownerId);
    when(groupRepository.findByIdForUpdate(groupId)).thenReturn(Optional.of(group));
    when(groupMemberRepository.findAllByGroupId(groupId)).thenReturn(List.of(ownerMember));
    when(practiceRepository.findAllByGroupId(groupId)).thenReturn(List.of(practice));
    when(problemSetRepository.findAllByGroupId(groupId)).thenReturn(List.of(problemSet));

    service().closeGroup(groupId, ownerId);

    InOrder deletionOrder =
        org.mockito.Mockito.inOrder(
            practiceItemRepository,
            practiceRepository,
            problemSetItemRepository,
            problemSetRepository,
            groupMemberRepository,
            groupRepository);
    deletionOrder.verify(practiceItemRepository).deleteAllByPracticeId(any());
    deletionOrder.verify(practiceRepository).delete(practice);
    deletionOrder.verify(problemSetItemRepository).deleteAllByProblemSetId(any());
    deletionOrder.verify(problemSetRepository).delete(problemSet);
    deletionOrder.verify(groupMemberRepository).deleteAll(List.of(ownerMember));
    deletionOrder.verify(groupRepository).delete(group);
    verify(groupRepository).findByIdForUpdate(groupId);
    verifyNoInteractions(userAccountRepository);
  }

  @Test
  void closeGroupRejectsWhenMemberRemains() {
    UUID groupId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    when(groupRepository.findByIdForUpdate(groupId))
        .thenReturn(Optional.of(new Group("알고리즘 스터디", ownerId)));
    when(groupMemberRepository.findAllByGroupId(groupId))
        .thenReturn(
            List.of(
                new GroupMember(groupId, ownerId, GroupRole.OWNER),
                new GroupMember(groupId, UUID.randomUUID(), GroupRole.MEMBER)));

    assertThatThrownBy(() -> service().closeGroup(groupId, ownerId))
        .isInstanceOf(GroupNotEmptyException.class);

    verifyNoInteractions(
        practiceRepository,
        practiceItemRepository,
        problemSetRepository,
        problemSetItemRepository,
        userAccountRepository);
    verify(groupMemberRepository, never()).deleteAll(any());
    verify(groupRepository, never()).delete(any(Group.class));
  }

  @Test
  void closeGroupRejectsWhenAdminRemains() {
    UUID groupId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();
    when(groupRepository.findByIdForUpdate(groupId))
        .thenReturn(Optional.of(new Group("알고리즘 스터디", ownerId)));
    when(groupMemberRepository.findAllByGroupId(groupId))
        .thenReturn(
            List.of(
                new GroupMember(groupId, ownerId, GroupRole.OWNER),
                new GroupMember(groupId, UUID.randomUUID(), GroupRole.MEMBER)));

    assertThatThrownBy(() -> service().closeGroup(groupId, ownerId))
        .isInstanceOf(GroupNotEmptyException.class);
  }

  @Test
  void closeGroupRejectsNonOwnerRequester() {
    UUID groupId = UUID.randomUUID();
    when(groupRepository.findByIdForUpdate(groupId))
        .thenReturn(Optional.of(new Group("알고리즘 스터디", UUID.randomUUID())));

    assertThatThrownBy(() -> service().closeGroup(groupId, UUID.randomUUID()))
        .isInstanceOf(GroupOwnerRequiredException.class);

    verify(groupMemberRepository, never()).findAllByGroupId(groupId);
    verify(groupMemberRepository, never()).deleteAll(any());
    verify(groupRepository, never()).delete(any(Group.class));
    verifyNoInteractions(
        practiceRepository,
        practiceItemRepository,
        problemSetRepository,
        problemSetItemRepository,
        userAccountRepository);
  }

  @Test
  void closeGroupRejectsMissingGroup() {
    UUID groupId = UUID.randomUUID();
    when(groupRepository.findByIdForUpdate(groupId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service().closeGroup(groupId, UUID.randomUUID()))
        .isInstanceOf(GroupNotFoundException.class);

    verify(groupMemberRepository, never()).findAllByGroupId(groupId);
    verify(groupMemberRepository, never()).deleteAll(any());
    verify(groupRepository, never()).delete(any(Group.class));
    verifyNoInteractions(
        practiceRepository,
        practiceItemRepository,
        problemSetRepository,
        problemSetItemRepository,
        userAccountRepository);
  }

  @Test
  void joinGroupUsesLockedGroupLookup() {
    UUID groupId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    when(groupRepository.findByIdForUpdate(groupId))
        .thenReturn(Optional.of(new Group("알고리즘 스터디", UUID.randomUUID())));
    when(groupMemberRepository.existsByGroupIdAndUserId(groupId, userId)).thenReturn(false);

    service().joinGroup(groupId, userId);

    verify(groupRepository).findByIdForUpdate(groupId);
    verify(groupRepository, never()).findById(groupId);
    verify(groupMemberRepository).save(any(GroupMember.class));
  }

  private GroupDbService service() {
    return new GroupDbService(
        groupRepository,
        groupMemberRepository,
        userAccountRepository,
        problemSetRepository,
        problemSetItemRepository,
        practiceRepository,
        practiceItemRepository);
  }

  private UserAccount userAccount(UUID id, String email, String nickname) {
    LocalDateTime now = LocalDateTime.now();
    return new UserAccount(id.toString(), email, nickname, "password", now, now);
  }
}
