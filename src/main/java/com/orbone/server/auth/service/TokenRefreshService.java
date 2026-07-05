package com.orbone.server.auth.service;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.orbone.server.auth.jwt.JwtProvider;

@Service
@Profile("db")
public class TokenRefreshService {

    private final RefreshTokenService refreshTokenService;
    private final JwtProvider jwtProvider;

    public TokenRefreshService(
            RefreshTokenService refreshTokenService,
            JwtProvider jwtProvider) {
        this.refreshTokenService = refreshTokenService;
        this.jwtProvider = jwtProvider;
    }

    @Transactional
    public LoginResult refresh(String refreshToken) {
        if (!StringUtils.hasText(refreshToken)) {
            throw new InvalidRefreshTokenException();
        }

        RefreshTokenResult rotatedRefreshToken =
                refreshTokenService.rotate(refreshToken);
        String accessToken = jwtProvider.createAccessToken(
                rotatedRefreshToken.userId());

        return new LoginResult(accessToken, rotatedRefreshToken.token());
    }
}
