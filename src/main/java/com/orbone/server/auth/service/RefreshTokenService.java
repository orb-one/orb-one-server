package com.orbone.server.auth.service;

import com.orbone.server.auth.cookie.AuthCookieProperties;
import com.orbone.server.auth.entity.RefreshToken;
import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.RefreshTokenRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("db")
public class RefreshTokenService {

  private static final int TOKEN_BYTE_LENGTH = 64;

  private final RefreshTokenRepository refreshTokenRepository;
  private final Duration refreshTokenTtl;
  private final SecureRandom secureRandom;

  @Autowired
  public RefreshTokenService(
      RefreshTokenRepository refreshTokenRepository, AuthCookieProperties authCookieProperties) {
    this(refreshTokenRepository, authCookieProperties.getRefreshMaxAge(), new SecureRandom());
  }

  RefreshTokenService(
      RefreshTokenRepository refreshTokenRepository,
      Duration refreshTokenTtl,
      SecureRandom secureRandom) {
    this.refreshTokenRepository = refreshTokenRepository;
    this.refreshTokenTtl = refreshTokenTtl;
    this.secureRandom = secureRandom;
  }

  @Transactional
  public RefreshTokenResult issue(UserAccount userAccount) {
    return issue(userAccount, UUID.randomUUID().toString());
  }

  @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
  public RefreshTokenResult rotate(String token) {
    LocalDateTime now = LocalDateTime.now();
    RefreshToken currentToken =
        refreshTokenRepository
            .findByTokenHashForUpdate(hash(token))
            .orElseThrow(() -> new InvalidRefreshTokenException(RefreshFailureReason.UNKNOWN));

    if (currentToken.isRevoked()) {
      refreshTokenRepository.revokeActiveByTokenFamilyId(currentToken.getTokenFamilyId(), now);
      throw new InvalidRefreshTokenException(RefreshFailureReason.REUSED);
    }

    if (currentToken.isExpired(now)) {
      throw new InvalidRefreshTokenException(RefreshFailureReason.EXPIRED);
    }

    currentToken.revoke(now);
    refreshTokenRepository.save(currentToken);

    return issue(currentToken.getUser(), currentToken.getTokenFamilyId());
  }

  @Transactional
  public void revokeIfPresent(String token) {
    refreshTokenRepository
        .findByTokenHashForUpdate(hash(token))
        .ifPresent(
            refreshToken -> {
              LocalDateTime now = LocalDateTime.now();
              if (refreshToken.isRevoked()) {
                refreshTokenRepository.revokeActiveByTokenFamilyId(
                    refreshToken.getTokenFamilyId(), now);
                return;
              }

              refreshToken.revoke(now);
              refreshTokenRepository.save(refreshToken);
            });
  }

  @Transactional
  public int revokeAllForUser(String userId) {
    return refreshTokenRepository.revokeActiveByUserId(userId, LocalDateTime.now());
  }

  @Transactional(readOnly = true)
  public Optional<String> findTokenFamilyId(String token) {
    return refreshTokenRepository.findByTokenHash(hash(token)).map(RefreshToken::getTokenFamilyId);
  }

  private RefreshTokenResult issue(UserAccount userAccount, String tokenFamilyId) {
    String token = generateToken();
    String tokenHash = hash(token);
    RefreshToken refreshToken =
        RefreshToken.create(
            userAccount, tokenHash, tokenFamilyId, LocalDateTime.now().plus(refreshTokenTtl));

    refreshTokenRepository.save(refreshToken);

    return new RefreshTokenResult(token, userAccount.getId());
  }

  String hash(String token) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hashed = digest.digest(token.getBytes(StandardCharsets.UTF_8));
      return Base64.getUrlEncoder().withoutPadding().encodeToString(hashed);
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 algorithm is not available.", exception);
    }
  }

  private String generateToken() {
    byte[] bytes = new byte[TOKEN_BYTE_LENGTH];
    secureRandom.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }
}
