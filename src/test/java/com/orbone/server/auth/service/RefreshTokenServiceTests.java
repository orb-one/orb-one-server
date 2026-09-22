package com.orbone.server.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.orbone.server.auth.entity.RefreshToken;
import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.RefreshTokenRepository;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RefreshTokenServiceTests {

  private final RefreshTokenRepository refreshTokenRepository = mock(RefreshTokenRepository.class);
  private final RefreshTokenService refreshTokenService =
      new RefreshTokenService(
          refreshTokenRepository, Duration.ofDays(7), new SecureRandom(new byte[] {1, 2, 3, 4}));

  @Test
  void issueStoresRefreshTokenHashOnly() {
    UserAccount userAccount = userAccount();

    RefreshTokenResult result = refreshTokenService.issue(userAccount);

    ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
    verify(refreshTokenRepository).save(captor.capture());

    RefreshToken refreshToken = captor.getValue();
    assertThat(result.token()).isNotBlank();
    assertThat(refreshToken.getTokenHash()).isNotBlank();
    assertThat(refreshToken.getTokenHash()).isNotEqualTo(result.token());
    assertThat(refreshToken.getTokenHash()).isEqualTo(refreshTokenService.hash(result.token()));
    assertThat(refreshToken.getUser()).isEqualTo(userAccount);
    assertThat(refreshToken.getTokenFamilyId()).isNotBlank();
    assertThat(refreshToken.getRevokedAt()).isNull();
    assertThat(refreshToken.getCreatedAt()).isNotNull();
    assertThat(refreshToken.getUpdatedAt()).isNotNull();
  }

  @Test
  void issueCreatesSevenDayExpiration() {
    LocalDateTime beforeIssue = LocalDateTime.now();

    refreshTokenService.issue(userAccount());

    ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
    verify(refreshTokenRepository).save(captor.capture());

    LocalDateTime expiresAt = captor.getValue().getExpiresAt();
    Duration minDuration = Duration.between(beforeIssue, expiresAt);
    Duration maxDuration = Duration.between(LocalDateTime.now(), expiresAt);

    assertThat(minDuration).isGreaterThanOrEqualTo(Duration.ofDays(7));
    assertThat(maxDuration).isLessThanOrEqualTo(Duration.ofDays(7));
  }

  @Test
  void issueCreatesDifferentTokens() {
    RefreshTokenResult first = refreshTokenService.issue(userAccount());
    RefreshTokenResult second = refreshTokenService.issue(userAccount());

    assertThat(first.token()).isNotEqualTo(second.token());
  }

  @Test
  void rotateRevokesCurrentTokenAndStoresNewTokenInSameFamily() {
    UserAccount userAccount = userAccount();
    String currentRawToken = "current-refresh-token";
    RefreshToken currentRefreshToken =
        refreshToken(
            userAccount,
            refreshTokenService.hash(currentRawToken),
            "11111111-1111-1111-1111-111111111111",
            LocalDateTime.now().plusDays(1),
            null);

    when(refreshTokenRepository.findByTokenHashForUpdate(refreshTokenService.hash(currentRawToken)))
        .thenReturn(Optional.of(currentRefreshToken));

    RefreshTokenResult result = refreshTokenService.rotate(currentRawToken);

    ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
    verify(refreshTokenRepository, times(2)).save(captor.capture());
    List<RefreshToken> savedTokens = captor.getAllValues();
    RefreshToken revokedToken = savedTokens.get(0);
    RefreshToken newToken = savedTokens.get(1);

    assertThat(result.token()).isNotBlank();
    assertThat(result.userId()).isEqualTo(userAccount.getId());
    assertThat(revokedToken.getRevokedAt()).isNotNull();
    assertThat(newToken.getTokenHash()).isEqualTo(refreshTokenService.hash(result.token()));
    assertThat(newToken.getTokenHash()).isNotEqualTo(currentRawToken);
    assertThat(newToken.getTokenFamilyId()).isEqualTo(currentRefreshToken.getTokenFamilyId());
    assertThat(newToken.getUser()).isEqualTo(userAccount);
    assertThat(newToken.getRevokedAt()).isNull();
    verify(refreshTokenRepository)
        .findByTokenHashForUpdate(refreshTokenService.hash(currentRawToken));
    verify(refreshTokenRepository, never())
        .findByTokenHash(refreshTokenService.hash(currentRawToken));
    verify(refreshTokenRepository, never()).revokeActiveByTokenFamilyId(any(), any());
  }

  @Test
  void rotateRejectsMissingRefreshToken() {
    when(refreshTokenRepository.findByTokenHashForUpdate(
            refreshTokenService.hash("missing-refresh-token")))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> refreshTokenService.rotate("missing-refresh-token"))
        .isInstanceOfSatisfying(
            InvalidRefreshTokenException.class,
            exception -> assertThat(exception.reason()).isEqualTo(RefreshFailureReason.UNKNOWN));
    verify(refreshTokenRepository, never()).revokeActiveByTokenFamilyId(any(), any());
  }

  @Test
  void rotateRejectsExpiredRefreshToken() {
    String currentRawToken = "expired-refresh-token";
    RefreshToken expiredRefreshToken =
        refreshToken(
            userAccount(),
            refreshTokenService.hash(currentRawToken),
            "11111111-1111-1111-1111-111111111111",
            LocalDateTime.now().minusSeconds(1),
            null);

    when(refreshTokenRepository.findByTokenHashForUpdate(refreshTokenService.hash(currentRawToken)))
        .thenReturn(Optional.of(expiredRefreshToken));

    assertThatThrownBy(() -> refreshTokenService.rotate(currentRawToken))
        .isInstanceOfSatisfying(
            InvalidRefreshTokenException.class,
            exception -> assertThat(exception.reason()).isEqualTo(RefreshFailureReason.EXPIRED));
    verify(refreshTokenRepository, never()).revokeActiveByTokenFamilyId(any(), any());
  }

  @Test
  void rotateRejectsRevokedRefreshToken() {
    String currentRawToken = "revoked-refresh-token";
    RefreshToken revokedRefreshToken =
        refreshToken(
            userAccount(),
            refreshTokenService.hash(currentRawToken),
            "11111111-1111-1111-1111-111111111111",
            LocalDateTime.now().plusDays(1),
            LocalDateTime.now());

    when(refreshTokenRepository.findByTokenHashForUpdate(refreshTokenService.hash(currentRawToken)))
        .thenReturn(Optional.of(revokedRefreshToken));

    assertThatThrownBy(() -> refreshTokenService.rotate(currentRawToken))
        .isInstanceOfSatisfying(
            InvalidRefreshTokenException.class,
            exception -> assertThat(exception.reason()).isEqualTo(RefreshFailureReason.REUSED));
    verify(refreshTokenRepository)
        .revokeActiveByTokenFamilyId(
            eq(revokedRefreshToken.getTokenFamilyId()), any(LocalDateTime.class));
  }

  @Test
  void revokeIfPresentRevokesActiveRefreshToken() {
    String currentRawToken = "current-refresh-token";
    RefreshToken refreshToken =
        refreshToken(
            userAccount(),
            refreshTokenService.hash(currentRawToken),
            "11111111-1111-1111-1111-111111111111",
            LocalDateTime.now().plusDays(1),
            null);

    when(refreshTokenRepository.findByTokenHashForUpdate(refreshTokenService.hash(currentRawToken)))
        .thenReturn(Optional.of(refreshToken));

    refreshTokenService.revokeIfPresent(currentRawToken);

    ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
    verify(refreshTokenRepository).save(captor.capture());
    assertThat(captor.getValue().getRevokedAt()).isNotNull();
    verify(refreshTokenRepository)
        .findByTokenHashForUpdate(refreshTokenService.hash(currentRawToken));
    verify(refreshTokenRepository, never())
        .findByTokenHash(refreshTokenService.hash(currentRawToken));
    verify(refreshTokenRepository, never()).revokeActiveByTokenFamilyId(any(), any());
  }

  @Test
  void revokeIfPresentDoesNothingWhenRefreshTokenIsMissing() {
    String currentRawToken = "missing-refresh-token";

    when(refreshTokenRepository.findByTokenHashForUpdate(refreshTokenService.hash(currentRawToken)))
        .thenReturn(Optional.empty());

    refreshTokenService.revokeIfPresent(currentRawToken);

    verify(refreshTokenRepository, never()).save(any());
    verify(refreshTokenRepository)
        .findByTokenHashForUpdate(refreshTokenService.hash(currentRawToken));
    verify(refreshTokenRepository, never())
        .findByTokenHash(refreshTokenService.hash(currentRawToken));
    verify(refreshTokenRepository, never()).revokeActiveByTokenFamilyId(any(), any());
  }

  @Test
  void revokeIfPresentRevokesActiveTokensInFamilyWhenRefreshTokenIsAlreadyRevoked() {
    String currentRawToken = "revoked-refresh-token";
    RefreshToken revokedRefreshToken =
        refreshToken(
            userAccount(),
            refreshTokenService.hash(currentRawToken),
            "11111111-1111-1111-1111-111111111111",
            LocalDateTime.now().plusDays(1),
            LocalDateTime.now());

    when(refreshTokenRepository.findByTokenHashForUpdate(refreshTokenService.hash(currentRawToken)))
        .thenReturn(Optional.of(revokedRefreshToken));

    refreshTokenService.revokeIfPresent(currentRawToken);

    verify(refreshTokenRepository, never()).save(any());
    verify(refreshTokenRepository)
        .findByTokenHashForUpdate(refreshTokenService.hash(currentRawToken));
    verify(refreshTokenRepository, never())
        .findByTokenHash(refreshTokenService.hash(currentRawToken));
    verify(refreshTokenRepository)
        .revokeActiveByTokenFamilyId(
            eq(revokedRefreshToken.getTokenFamilyId()), any(LocalDateTime.class));
  }

  @Test
  void revokeAllForUserRevokesActiveRefreshTokens() {
    String userId = "00000000-0000-0000-0000-000000000001";
    when(refreshTokenRepository.revokeActiveByUserId(eq(userId), any(LocalDateTime.class)))
        .thenReturn(2);

    int revokedCount = refreshTokenService.revokeAllForUser(userId);

    assertThat(revokedCount).isEqualTo(2);
    verify(refreshTokenRepository).revokeActiveByUserId(eq(userId), any(LocalDateTime.class));
  }

  @Test
  void findTokenFamilyIdUsesStoredTokenHash() {
    String rawToken = "current-refresh-token";
    RefreshToken refreshToken =
        refreshToken(
            userAccount(),
            refreshTokenService.hash(rawToken),
            "11111111-1111-1111-1111-111111111111",
            LocalDateTime.now().plusDays(1),
            null);
    when(refreshTokenRepository.findByTokenHash(refreshTokenService.hash(rawToken)))
        .thenReturn(Optional.of(refreshToken));

    Optional<String> tokenFamilyId = refreshTokenService.findTokenFamilyId(rawToken);

    assertThat(tokenFamilyId).contains(refreshToken.getTokenFamilyId());
    verify(refreshTokenRepository).findByTokenHash(refreshTokenService.hash(rawToken));
  }

  private static RefreshToken refreshToken(
      UserAccount userAccount,
      String tokenHash,
      String tokenFamilyId,
      LocalDateTime expiresAt,
      LocalDateTime revokedAt) {
    LocalDateTime now = LocalDateTime.now();
    return new RefreshToken(
        "22222222-2222-2222-2222-222222222222",
        userAccount,
        tokenHash,
        tokenFamilyId,
        expiresAt,
        revokedAt,
        now,
        now);
  }

  private static UserAccount userAccount() {
    LocalDateTime now = LocalDateTime.now();
    return new UserAccount(
        "00000000-0000-0000-0000-000000000001",
        "test@example.com",
        "tester",
        "hashed-password",
        now,
        now);
  }
}
