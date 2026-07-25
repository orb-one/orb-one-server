package com.orbone.server.user.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.auth.service.PasswordChangeService;
import com.orbone.server.common.security.ActiveUserNotFoundException;
import com.orbone.server.user.dto.UserMeResponse;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

class UserControllerTests {

  private static final String USER_ID = "550e8400-e29b-41d4-a716-446655440000";

  private final ObjectProvider<PasswordChangeService> passwordChangeServiceProvider = mock();
  private final ObjectProvider<UserAccountRepository> userAccountRepositoryProvider = mock();
  private final UserAccountRepository userAccountRepository = mock();
  private final UserController userController =
      new UserController(passwordChangeServiceProvider, userAccountRepositoryProvider);

  @Test
  void getMeReturnsMockUserWhenDbRepositoryIsUnavailable() {
    when(userAccountRepositoryProvider.getIfAvailable()).thenReturn(null);

    UserMeResponse response = userController.getMe(USER_ID).getBody();

    assertThat(response)
        .isEqualTo(
            new UserMeResponse(
                java.util.UUID.fromString(USER_ID), "user@example.com", "orbone-user"));
  }

  @Test
  void getMeReturnsAuthenticatedDbUser() {
    UserAccount userAccount =
        new UserAccount(
            USER_ID,
            "member@example.com",
            "member",
            "hashed-password",
            LocalDateTime.now(),
            LocalDateTime.now());
    when(userAccountRepositoryProvider.getIfAvailable()).thenReturn(userAccountRepository);
    when(userAccountRepository.findById(USER_ID)).thenReturn(Optional.of(userAccount));

    UserMeResponse response = userController.getMe(USER_ID).getBody();

    assertThat(response)
        .isEqualTo(
            new UserMeResponse(java.util.UUID.fromString(USER_ID), "member@example.com", "member"));
    verify(userAccountRepository).findById(USER_ID);
  }

  @Test
  void getMeRejectsMissingAuthenticatedDbUser() {
    when(userAccountRepositoryProvider.getIfAvailable()).thenReturn(userAccountRepository);
    when(userAccountRepository.findById(USER_ID)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> userController.getMe(USER_ID))
        .isInstanceOf(ActiveUserNotFoundException.class);
  }
}
