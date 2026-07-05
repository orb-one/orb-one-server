package com.orbone.server.auth.service;

import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.orbone.server.auth.dto.LoginRequest;
import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.auth.repository.UserAccountRepository;

@Service
@Profile("db")
public class LoginService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final RefreshTokenService refreshTokenService;

    public LoginService(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            JwtProvider jwtProvider,
            RefreshTokenService refreshTokenService) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtProvider = jwtProvider;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public LoginResult login(LoginRequest request) {
        UserAccount userAccount = userAccountRepository
                .findByUsername(request.getEmail())
                .orElseThrow(InvalidLoginException::new);

        if (!passwordEncoder.matches(
                request.getPassword(),
                userAccount.getHashedPassphrase())) {
            throw new InvalidLoginException();
        }

        String accessToken =
                jwtProvider.createAccessToken(userAccount.getId());
        RefreshTokenResult refreshToken =
                refreshTokenService.issue(userAccount);

        return new LoginResult(accessToken, refreshToken.token());
    }
}
