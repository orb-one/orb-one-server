package com.orbone.server.user.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.common.security.ActiveUserNotFoundException;
import com.orbone.server.group.repository.GroupMemberRepository;
import com.orbone.server.group.repository.GroupRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AccountDeletionServiceTests {

  private static final String USER_ID = "550e8400-e29b-41d4-a716-446655440000";

  private final UserAccountRepository userAccountRepository = mock();
  private final GroupRepository groupRepository = mock();
  private final GroupMemberRepository groupMemberRepository = mock();
  private final AccountDeletionService accountDeletionService =
      new AccountDeletionService(userAccountRepository, groupRepository, groupMemberRepository);

  @Test
  void deleteAccountRejectsUserWhoOwnsGroup() {
    when(groupRepository.existsByOwnerId(UUID.fromString(USER_ID))).thenReturn(true);

    assertThatThrownBy(() -> accountDeletionService.deleteAccount(USER_ID))
        .isInstanceOf(UserOwnsGroupException.class);

    verify(userAccountRepository, never()).deleteById(USER_ID);
    verify(groupMemberRepository, never()).deleteByUserId(UUID.fromString(USER_ID));
  }

  @Test
  void deleteAccountRemovesMembershipThenUser() {
    when(groupRepository.existsByOwnerId(UUID.fromString(USER_ID))).thenReturn(false);
    when(userAccountRepository.existsById(USER_ID)).thenReturn(true);

    accountDeletionService.deleteAccount(USER_ID);

    verify(groupMemberRepository).deleteByUserId(UUID.fromString(USER_ID));
    verify(userAccountRepository).deleteById(USER_ID);
  }

  @Test
  void deleteAccountRejectsMissingUser() {
    when(groupRepository.existsByOwnerId(UUID.fromString(USER_ID))).thenReturn(false);
    when(userAccountRepository.existsById(USER_ID)).thenReturn(false);

    assertThatThrownBy(() -> accountDeletionService.deleteAccount(USER_ID))
        .isInstanceOf(ActiveUserNotFoundException.class);

    verify(groupMemberRepository, never()).deleteByUserId(UUID.fromString(USER_ID));
  }
}
