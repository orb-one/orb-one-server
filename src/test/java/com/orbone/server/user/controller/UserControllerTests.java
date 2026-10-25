package com.orbone.server.user.controller;

import static com.orbone.server.support.fixture.UserAccountFixture.admin;
import static com.orbone.server.support.fixture.UserAccountFixture.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.orbone.server.auth.cookie.AuthCookieService;
import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.entity.UserRole;
import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.auth.service.PasswordChangeService;
import com.orbone.server.common.security.ActiveUserNotFoundException;
import com.orbone.server.group.GroupRole;
import com.orbone.server.group.dto.MyGroupResponse;
import com.orbone.server.group.service.GroupService;
import com.orbone.server.user.dto.NicknameUpdateRequest;
import com.orbone.server.user.dto.UserMeResponse;
import com.orbone.server.user.service.AccountDeletionService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

class UserControllerTests {

  private static final String USER_ID = "550e8400-e29b-41d4-a716-446655440000";

  private final ObjectProvider<PasswordChangeService> passwordChangeServiceProvider = mock();
  private final ObjectProvider<UserAccountRepository> userAccountRepositoryProvider = mock();
  private final ObjectProvider<AccountDeletionService> accountDeletionServiceProvider = mock();
  private final UserAccountRepository userAccountRepository = mock();
  private final AccountDeletionService accountDeletionService = mock();
  private final AuthCookieService authCookieService = mock();
  private final GroupService groupService = mock();
  private final UserController userController =
      new UserController(
          passwordChangeServiceProvider,
          userAccountRepositoryProvider,
          accountDeletionServiceProvider,
          authCookieService,
          groupService);

  @Test
  void getMeReturnsMockUserWhenDbRepositoryIsUnavailable() {
    when(userAccountRepositoryProvider.getIfAvailable()).thenReturn(null);

    UserMeResponse response = userController.getMe(USER_ID).getBody();

    assertThat(response)
        .isEqualTo(
            new UserMeResponse(
                java.util.UUID.fromString(USER_ID),
                "user@example.com",
                "orbone-user",
                UserRole.USER));
  }

  @Test
  void getMeReturnsAuthenticatedDbUser() {
    UserAccount userAccount = user(USER_ID, "member@example.com", "member");
    when(userAccountRepositoryProvider.getIfAvailable()).thenReturn(userAccountRepository);
    when(userAccountRepository.findById(USER_ID)).thenReturn(Optional.of(userAccount));

    UserMeResponse response = userController.getMe(USER_ID).getBody();

    assertThat(response)
        .isEqualTo(
            new UserMeResponse(
                java.util.UUID.fromString(USER_ID), "member@example.com", "member", UserRole.USER));
    verify(userAccountRepository).findById(USER_ID);
  }

  @Test
  void getMeReturnsAuthenticatedAdminRole() {
    UserAccount userAccount = admin(USER_ID);
    when(userAccountRepositoryProvider.getIfAvailable()).thenReturn(userAccountRepository);
    when(userAccountRepository.findById(USER_ID)).thenReturn(Optional.of(userAccount));

    UserMeResponse response = userController.getMe(USER_ID).getBody();

    assertThat(response.role()).isEqualTo(UserRole.ADMIN);
  }

  @Test
  void getMeRejectsMissingAuthenticatedDbUser() {
    when(userAccountRepositoryProvider.getIfAvailable()).thenReturn(userAccountRepository);
    when(userAccountRepository.findById(USER_ID)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> userController.getMe(USER_ID))
        .isInstanceOf(ActiveUserNotFoundException.class);
  }

  @Test
  void getMyGroupsUsesAuthenticatedUserId() {
    List<MyGroupResponse> responses =
        List.of(
            new MyGroupResponse(
                UUID.randomUUID(), "알고리즘 스터디", GroupRole.MEMBER, LocalDateTime.now()));
    when(groupService.getMyGroups(UUID.fromString(USER_ID))).thenReturn(responses);

    List<MyGroupResponse> response = userController.getMyGroups(USER_ID).getBody();

    assertThat(response).isEqualTo(responses);
    verify(groupService).getMyGroups(UUID.fromString(USER_ID));
  }

  @Test
  void updateNicknameReturnsMockUserWithUpdatedNicknameWhenRepositoryIsUnavailable() {
    when(userAccountRepositoryProvider.getIfAvailable()).thenReturn(null);

    UserMeResponse response =
        userController.updateNickname(USER_ID, new NicknameUpdateRequest("new-nickname")).getBody();

    assertThat(response)
        .isEqualTo(
            new UserMeResponse(
                java.util.UUID.fromString(USER_ID),
                "user@example.com",
                "new-nickname",
                UserRole.USER));
  }

  @Test
  void updateNicknameChangesAuthenticatedDbUser() {
    UserAccount userAccount = user(USER_ID, "member@example.com", "member");
    when(userAccountRepositoryProvider.getIfAvailable()).thenReturn(userAccountRepository);
    when(userAccountRepository.findById(USER_ID)).thenReturn(Optional.of(userAccount));

    UserMeResponse response =
        userController
            .updateNickname(USER_ID, new NicknameUpdateRequest("updated-member"))
            .getBody();

    assertThat(response.nickname()).isEqualTo("updated-member");
    assertThat(response.role()).isEqualTo(UserRole.USER);
    assertThat(userAccount.getNickname()).isEqualTo("updated-member");
    verify(userAccountRepository).save(userAccount);
  }

  @Test
  void updateNicknameRejectsDeletedAccount() {
    when(userAccountRepositoryProvider.getIfAvailable()).thenReturn(userAccountRepository);
    when(userAccountRepository.findById(USER_ID)).thenReturn(Optional.empty());

    assertThatThrownBy(
            () -> userController.updateNickname(USER_ID, new NicknameUpdateRequest("new-nickname")))
        .isInstanceOf(ActiveUserNotFoundException.class);
    verify(userAccountRepository, never()).save(any(UserAccount.class));
  }

  @Test
  void deleteMeUsesDbServiceWhenAvailable() {
    jakarta.servlet.http.HttpServletResponse servletResponse = mock();
    when(accountDeletionServiceProvider.getIfAvailable()).thenReturn(accountDeletionService);

    assertThat(userController.deleteMe(USER_ID, servletResponse).getStatusCode().value())
        .isEqualTo(204);

    verify(accountDeletionService).deleteAccount(USER_ID);
    verify(authCookieService).clearAuthCookies(servletResponse);
  }
}
