package com.orbone.server.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import com.orbone.server.auth.jwt.JwtProperties;
import com.orbone.server.auth.jwt.JwtProvider;

class TokenRefreshServiceTests {

    private static final String USER_ID =
            "00000000-0000-0000-0000-000000000001";

    private final RefreshTokenService refreshTokenService =
            mock(RefreshTokenService.class);
    private final JwtProvider jwtProvider =
            new JwtProvider(jwtProperties());
    private final TokenRefreshService tokenRefreshService =
            new TokenRefreshService(refreshTokenService, jwtProvider);

    @Test
    void refreshRotatesRefreshTokenAndReturnsNewAuthTokens() {
        when(refreshTokenService.rotate("current-refresh-token"))
                .thenReturn(new RefreshTokenResult(
                        "new-refresh-token",
                        USER_ID));

        LoginResult result =
                tokenRefreshService.refresh("current-refresh-token");

        assertThat(result.accessToken()).isNotBlank();
        assertThat(result.refreshToken()).isEqualTo("new-refresh-token");
        assertThat(jwtProvider.parseAccessToken(result.accessToken()).subject())
                .isEqualTo(USER_ID);
    }

    @Test
    void refreshRejectsBlankRefreshToken() {
        assertThatThrownBy(() -> tokenRefreshService.refresh(""))
                .isInstanceOf(InvalidRefreshTokenException.class);
        verifyNoInteractions(refreshTokenService);
    }

    private static JwtProperties jwtProperties() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(
                "test-jwt-secret-key-must-be-at-least-32-bytes");
        properties.setIssuer("orbone");
        properties.setAudience("orbone-web");
        properties.setAccessTokenTtl(Duration.ofMinutes(30));
        return properties;
    }
}
