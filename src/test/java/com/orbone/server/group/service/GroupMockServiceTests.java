package com.orbone.server.group.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.orbone.server.group.dto.GroupHomeResponse;
import com.orbone.server.group.dto.GroupNameUpdateRequest;
import com.orbone.server.group.dto.GroupNameUpdateResponse;
import com.orbone.server.group.dto.MyGroupResponse;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GroupMockServiceTests {

  private final GroupMockService groupMockService = new GroupMockService();

  @Test
  void updateGroupNameReturnsRequestedValues() {
    UUID groupId = UUID.randomUUID();

    GroupNameUpdateResponse response =
        groupMockService.updateGroupName(
            groupId, UUID.randomUUID(), new GroupNameUpdateRequest("변경된 그룹"));

    assertThat(response.groupId()).isEqualTo(groupId);
    assertThat(response.name()).isEqualTo("변경된 그룹");
  }

  @Test
  void removeMemberSupportsTheSameVoidContract() {
    assertThatCode(
            () ->
                groupMockService.removeMember(
                    UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()))
        .doesNotThrowAnyException();
  }

  @Test
  void removeMemberRejectsSelfRemoval() {
    UUID ownerId = UUID.randomUUID();

    assertThatThrownBy(() -> groupMockService.removeMember(UUID.randomUUID(), ownerId, ownerId))
        .isInstanceOf(InvalidGroupMemberRemovalException.class);
  }

  @Test
  void closeGroupSupportsTheSameVoidContract() {
    assertThatCode(() -> groupMockService.closeGroup(UUID.randomUUID(), UUID.randomUUID()))
        .doesNotThrowAnyException();
  }

  @Test
  void getMyGroupsReturnsGroupsInLatestCreationOrder() {
    List<MyGroupResponse> responses = groupMockService.getMyGroups(UUID.randomUUID());

    assertThat(responses).hasSize(2);
    assertThat(responses.get(0).createdAt()).isAfter(responses.get(1).createdAt());
  }

  @Test
  void getGroupHomeReturnsFullEmailsToMockOwner() {
    UUID ownerId = UUID.fromString("3f2504e0-4f89-11d3-9a0c-0305e82c3301");

    GroupHomeResponse response = groupMockService.getGroupHome(UUID.randomUUID(), ownerId);

    assertThat(response.members())
        .extracting(member -> member.email())
        .containsExactly("owner@example.com", "beaver@example.com", "newbie@example.com");
  }

  @Test
  void getGroupHomeReturnsMaskedEmailsToMockMember() {
    GroupHomeResponse response =
        groupMockService.getGroupHome(UUID.randomUUID(), UUID.randomUUID());

    assertThat(response.members())
        .extracting(member -> member.email())
        .containsExactly("ow***@example.com", "be***@example.com", "ne***@example.com");
  }
}
