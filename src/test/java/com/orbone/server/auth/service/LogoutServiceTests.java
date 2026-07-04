package com.orbone.server.auth.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.Test;

class LogoutServiceTests {

    private final RefreshTokenService refreshTokenService =
            mock(RefreshTokenService.class);
    private final LogoutService logoutService =
            new LogoutService(refreshTokenService);

    @Test
    void logoutRevokesRefreshTokenWhenTokenExists() {
        logoutService.logout("current-refresh-token");

        verify(refreshTokenService).revokeIfPresent("current-refresh-token");
    }

    @Test
    void logoutDoesNothingWhenRefreshTokenIsBlank() {
        logoutService.logout("");

        verifyNoInteractions(refreshTokenService);
    }

    @Test
    void logoutDoesNothingWhenRefreshTokenIsMissing() {
        logoutService.logout(null);

        verifyNoInteractions(refreshTokenService);
    }
}
