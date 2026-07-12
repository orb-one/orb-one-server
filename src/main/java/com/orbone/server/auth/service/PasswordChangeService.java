package com.orbone.server.auth.service;

import com.orbone.server.auth.repository.UserAccountRepository;
import java.time.LocalDateTime;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("db")
public class PasswordChangeService {

  private final UserAccountRepository userAccountRepository;
  private final PasswordEncoder passwordEncoder;
  private final RefreshTokenService refreshTokenService;

  public PasswordChangeService(
      UserAccountRepository userAccountRepository,
      PasswordEncoder passwordEncoder,
      RefreshTokenService refreshTokenService) {
    this.userAccountRepository = userAccountRepository;
    this.passwordEncoder = passwordEncoder;
    this.refreshTokenService = refreshTokenService;
  }

  @Transactional
  public void changePassword(String userId, String currentPassword, String newPassword) {
    var userAccount =
        userAccountRepository.findById(userId).orElseThrow(InvalidLoginException::new);

    if (!passwordEncoder.matches(currentPassword, userAccount.getHashedPassphrase())) {
      throw new InvalidLoginException();
    }

    userAccount.changePassphrase(passwordEncoder.encode(newPassword), LocalDateTime.now());
    refreshTokenService.revokeAllForUser(userId);
  }
}
