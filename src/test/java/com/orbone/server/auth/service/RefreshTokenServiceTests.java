package com.orbone.server.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.orbone.server.auth.entity.RefreshToken;
import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.RefreshTokenRepository;

class RefreshTokenServiceTests {

    private final RefreshTokenRepository refreshTokenRepository =
            mock(RefreshTokenRepository.class);
    private final RefreshTokenService refreshTokenService =
            new RefreshTokenService(
                    refreshTokenRepository,
                    Duration.ofDays(7),
                    new SecureRandom(new byte[] {1, 2, 3, 4}));

    @Test
    void issueStoresRefreshTokenHashOnly() {
        UserAccount userAccount = userAccount();

        RefreshTokenResult result =
                refreshTokenService.issue(userAccount);

        ArgumentCaptor<RefreshToken> captor =
                ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());

        RefreshToken refreshToken = captor.getValue();
        assertThat(result.token()).isNotBlank();
        assertThat(refreshToken.getTokenHash()).isNotBlank();
        assertThat(refreshToken.getTokenHash()).isNotEqualTo(result.token());
        assertThat(refreshToken.getTokenHash())
                .isEqualTo(refreshTokenService.hash(result.token()));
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

        ArgumentCaptor<RefreshToken> captor =
                ArgumentCaptor.forClass(RefreshToken.class);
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
