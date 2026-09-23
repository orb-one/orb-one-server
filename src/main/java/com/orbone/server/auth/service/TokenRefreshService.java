package com.orbone.server.auth.service;

import com.orbone.server.auth.jwt.JwtProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Profile("db")
public class TokenRefreshService {

  private final RefreshTokenService refreshTokenService;
  private final JwtProvider jwtProvider;

  public TokenRefreshService(RefreshTokenService refreshTokenService, JwtProvider jwtProvider) {
    this.refreshTokenService = refreshTokenService;
    this.jwtProvider = jwtProvider;
  }

  @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
  public LoginResult refresh(String refreshToken) {
    if (!StringUtils.hasText(refreshToken)) {
      throw new InvalidRefreshTokenException(RefreshFailureReason.MISSING);
    }

    RefreshTokenResult rotatedRefreshToken = refreshTokenService.rotate(refreshToken);
    String accessToken = jwtProvider.createAccessToken(rotatedRefreshToken.userId());

    return new LoginResult(accessToken, rotatedRefreshToken.token());
  }
}
