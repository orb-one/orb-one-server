package com.orbone.server.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.group.dto.GroupCreateRequest;
import com.orbone.server.group.dto.GroupHomeResponse;
import com.orbone.server.group.service.GroupService;
import com.orbone.server.support.integration.MariaDbIntegrationTest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

class GroupMemberEmailMariaDbIntegrationTests extends MariaDbIntegrationTest {

  @Autowired private GroupService groupService;
  @Autowired private UserAccountRepository userAccountRepository;

  @Test
  @Transactional
  void returnsFullEmailsToOwnerAndMaskedEmailsToMember() {
    UUID ownerId = UUID.randomUUID();
    UUID memberId = UUID.randomUUID();
    userAccountRepository.saveAll(
        List.of(
            userAccount(ownerId, "owner@example.com", "소유자"),
            userAccount(memberId, "member@example.com", "멤버")));

    UUID groupId =
        groupService.createGroup(ownerId, new GroupCreateRequest("이메일 정책 검증 그룹")).groupId();
    groupService.joinGroup(groupId, memberId);

    GroupHomeResponse ownerResponse = groupService.getGroupHome(groupId, ownerId);
    GroupHomeResponse memberResponse = groupService.getGroupHome(groupId, memberId);

    assertThat(ownerResponse.members())
        .extracting(member -> member.userId(), member -> member.email())
        .containsExactlyInAnyOrder(
            tuple(ownerId, "owner@example.com"), tuple(memberId, "member@example.com"));
    assertThat(memberResponse.members())
        .extracting(member -> member.userId(), member -> member.email())
        .containsExactlyInAnyOrder(
            tuple(ownerId, "ow***@example.com"), tuple(memberId, "me***@example.com"));
  }

  private UserAccount userAccount(UUID id, String email, String nickname) {
    LocalDateTime now = LocalDateTime.now();
    return new UserAccount(id.toString(), email, nickname, "hashed-passphrase", now, now);
  }
}
