package com.orbone.server.group.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.group.GroupRole;
import com.orbone.server.group.dto.GroupLeaveResponse;
import com.orbone.server.group.dto.GroupOwnershipTransferResponse;
import com.orbone.server.group.entity.Group;
import com.orbone.server.group.entity.GroupMember;
import com.orbone.server.group.repository.GroupMemberRepository;
import com.orbone.server.group.repository.GroupRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GroupDbServiceTests {

  @Mock private GroupRepository groupRepository;
  @Mock private GroupMemberRepository groupMemberRepository;
  @Mock private UserAccountRepository userAccountRepository;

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
  void transferOwnershipChangesGroupAndMemberRoles() {
    UUID groupId = UUID.randomUUID();
    UUID previousOwnerId = UUID.randomUUID();
    UUID newOwnerId = UUID.randomUUID();
    Group group = new Group("알고리즘 스터디", previousOwnerId);
    GroupMember previousOwner = new GroupMember(groupId, previousOwnerId, GroupRole.OWNER);
    GroupMember newOwner = new GroupMember(groupId, newOwnerId, GroupRole.ADMIN);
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

  private GroupDbService service() {
    return new GroupDbService(groupRepository, groupMemberRepository, userAccountRepository);
  }
}
