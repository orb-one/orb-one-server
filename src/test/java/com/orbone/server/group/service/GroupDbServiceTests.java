package com.orbone.server.group.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.group.GroupRole;
import com.orbone.server.group.dto.GroupLeaveResponse;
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
    GroupDbService groupDbService =
        new GroupDbService(groupRepository, groupMemberRepository, userAccountRepository);
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, ownerId))
        .thenReturn(Optional.of(owner));

    assertThatThrownBy(() -> groupDbService.leaveGroup(groupId, ownerId))
        .isInstanceOf(GroupOwnerCannotLeaveException.class);
    verify(groupMemberRepository, never()).delete(owner);
  }

  @Test
  void leaveGroupDeletesNonOwnerMembership() {
    UUID groupId = UUID.randomUUID();
    UUID memberId = UUID.randomUUID();
    GroupMember member = new GroupMember(groupId, memberId, GroupRole.MEMBER);
    GroupDbService groupDbService =
        new GroupDbService(groupRepository, groupMemberRepository, userAccountRepository);
    when(groupMemberRepository.findByGroupIdAndUserId(groupId, memberId))
        .thenReturn(Optional.of(member));

    GroupLeaveResponse response = groupDbService.leaveGroup(groupId, memberId);

    assertThat(response.groupId()).isEqualTo(groupId);
    assertThat(response.userId()).isEqualTo(memberId);
    verify(groupMemberRepository).delete(member);
  }
}
