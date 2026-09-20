package com.orbone.server.auth.service;

import static com.orbone.server.support.fixture.UserAccountFixture.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.RefreshTokenRepository;
import com.orbone.server.auth.repository.UserAccountRepository;
import com.orbone.server.support.integration.MariaDbIntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class RefreshTokenMariaDbIntegrationTests extends MariaDbIntegrationTest {

  @Autowired private RefreshTokenService refreshTokenService;
  @Autowired private RefreshTokenRepository refreshTokenRepository;
  @Autowired private UserAccountRepository userAccountRepository;
  @Autowired private JdbcTemplate jdbcTemplate;

  private UserAccount userAccount;

  @BeforeEach
  void setUp() {
    userAccount = userAccountRepository.save(user());
  }

  @AfterEach
  void cleanUp() {
    jdbcTemplate.update("DELETE FROM refresh_token WHERE user_id = ?", userAccount.getId());
    jdbcTemplate.update("DELETE FROM `user` WHERE id = ?", userAccount.getId());
  }

  @Test
  void logoutWithStaleTokenAfterRotationRevokesNewTokenInSameFamily() {
    RefreshTokenResult initialToken = refreshTokenService.issue(userAccount);
    RefreshTokenResult rotatedToken = refreshTokenService.rotate(initialToken.token());

    refreshTokenService.revokeIfPresent(initialToken.token());

    assertThat(
            refreshTokenRepository.findByTokenHash(refreshTokenService.hash(rotatedToken.token())))
        .hasValueSatisfying(token -> assertThat(token.isRevoked()).isTrue());
    assertThatThrownBy(() -> refreshTokenService.rotate(rotatedToken.token()))
        .isInstanceOf(InvalidRefreshTokenException.class);
  }

  @Test
  void refreshWithStaleTokenAfterRotationRevokesNewTokenInSameFamily() {
    RefreshTokenResult initialToken = refreshTokenService.issue(userAccount);
    RefreshTokenResult rotatedToken = refreshTokenService.rotate(initialToken.token());

    assertThatThrownBy(() -> refreshTokenService.rotate(initialToken.token()))
        .isInstanceOf(InvalidRefreshTokenException.class);

    assertThat(
            refreshTokenRepository.findByTokenHash(refreshTokenService.hash(rotatedToken.token())))
        .hasValueSatisfying(token -> assertThat(token.isRevoked()).isTrue());
  }

  @Test
  void logoutKeepsAnotherTokenFamilyActive() {
    RefreshTokenResult loggedOutSession = refreshTokenService.issue(userAccount);
    RefreshTokenResult otherSession = refreshTokenService.issue(userAccount);

    refreshTokenService.revokeIfPresent(loggedOutSession.token());

    assertThat(
            refreshTokenRepository.findByTokenHash(
                refreshTokenService.hash(loggedOutSession.token())))
        .hasValueSatisfying(token -> assertThat(token.isRevoked()).isTrue());
    assertThat(
            refreshTokenRepository.findByTokenHash(refreshTokenService.hash(otherSession.token())))
        .hasValueSatisfying(token -> assertThat(token.isRevoked()).isFalse());
  }
}
