package com.orbone.server.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.UserAccountRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class PasswordChangeServiceTests {

  private static final String USER_ID = "00000000-0000-0000-0000-000000000001";

  private final UserAccountRepository userAccountRepository = mock(UserAccountRepository.class);
  private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
  private final RefreshTokenService refreshTokenService = mock(RefreshTokenService.class);
  private final PasswordChangeService passwordChangeService =
      new PasswordChangeService(userAccountRepository, passwordEncoder, refreshTokenService);

  @Test
  void changePasswordUpdatesHashedPasswordAndRevokesRefreshTokens() {
    UserAccount userAccount = userAccount(passwordEncoder.encode("old-password123!"));
    LocalDateTime previousUpdatedAt = userAccount.getUpdatedAt();
    when(userAccountRepository.findById(USER_ID)).thenReturn(Optional.of(userAccount));

    passwordChangeService.changePassword(USER_ID, "old-password123!", "new-password123!");

    assertThat(userAccount.getHashedPassphrase()).isNotEqualTo("new-password123!");
    assertThat(passwordEncoder.matches("new-password123!", userAccount.getHashedPassphrase()))
        .isTrue();
    assertThat(userAccount.getUpdatedAt()).isAfterOrEqualTo(previousUpdatedAt);
    verify(refreshTokenService).revokeAllForUser(USER_ID);
  }

  @Test
  void changePasswordRejectsUnknownUser() {
    when(userAccountRepository.findById(USER_ID)).thenReturn(Optional.empty());

    assertThatThrownBy(
            () ->
                passwordChangeService.changePassword(
                    USER_ID, "old-password123!", "new-password123!"))
        .isInstanceOf(InvalidLoginException.class);
    verify(refreshTokenService, never()).revokeAllForUser(USER_ID);
  }

  @Test
  void changePasswordRejectsInvalidCurrentPassword() {
    UserAccount userAccount = userAccount(passwordEncoder.encode("old-password123!"));
    when(userAccountRepository.findById(USER_ID)).thenReturn(Optional.of(userAccount));

    assertThatThrownBy(
            () ->
                passwordChangeService.changePassword(USER_ID, "wrong-password", "new-password123!"))
        .isInstanceOf(InvalidLoginException.class);
    assertThat(passwordEncoder.matches("old-password123!", userAccount.getHashedPassphrase()))
        .isTrue();
    verify(refreshTokenService, never()).revokeAllForUser(USER_ID);
  }

  private static UserAccount userAccount(String hashedPassphrase) {
    LocalDateTime now = LocalDateTime.now();
    return new UserAccount(USER_ID, "test@example.com", "tester", hashedPassphrase, now, now);
  }
}
