package com.orbone.server.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.orbone.server.auth.dto.LoginRequest;
import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.jwt.JwtProperties;
import com.orbone.server.auth.jwt.JwtProvider;
import com.orbone.server.auth.repository.UserAccountRepository;

class LoginServiceTests {

    private static final String USER_ID =
            "00000000-0000-0000-0000-000000000001";

    private final UserAccountRepository userAccountRepository =
            mock(UserAccountRepository.class);
    private final PasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();
    private final JwtProvider jwtProvider =
            new JwtProvider(jwtProperties());
    private final RefreshTokenService refreshTokenService =
            mock(RefreshTokenService.class);
    private final LoginService loginService = new LoginService(
            userAccountRepository,
            passwordEncoder,
            jwtProvider,
            refreshTokenService);

    @Test
    void loginReturnsAccessTokenForValidCredentials() {
        LoginRequest request = loginRequest(
                "test@example.com",
                "password123!");
        UserAccount userAccount = userAccount(
                request.getEmail(),
                passwordEncoder.encode(request.getPassword()));

        when(userAccountRepository.findByUsername(request.getEmail()))
                .thenReturn(Optional.of(userAccount));
        when(refreshTokenService.issue(userAccount))
                .thenReturn(new RefreshTokenResult(
                        "real-refresh-token",
                        USER_ID));

        LoginResult result = loginService.login(request);

        assertThat(result.accessToken()).isNotBlank();
        assertThat(result.refreshToken()).isEqualTo("real-refresh-token");
        assertThat(jwtProvider.parseAccessToken(result.accessToken()).subject())
                .isEqualTo(USER_ID);
    }

    @Test
    void loginRejectsUnknownEmail() {
        LoginRequest request = loginRequest(
                "missing@example.com",
                "password123!");

        when(userAccountRepository.findByUsername(request.getEmail()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> loginService.login(request))
                .isInstanceOf(InvalidLoginException.class);
    }

    @Test
    void loginRejectsInvalidPassword() {
        LoginRequest request = loginRequest(
                "test@example.com",
                "wrong-password");
        UserAccount userAccount = userAccount(
                request.getEmail(),
                passwordEncoder.encode("password123!"));

        when(userAccountRepository.findByUsername(request.getEmail()))
                .thenReturn(Optional.of(userAccount));

        assertThatThrownBy(() -> loginService.login(request))
                .isInstanceOf(InvalidLoginException.class);
    }

    private static LoginRequest loginRequest(String email, String password) {
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }

    private static UserAccount userAccount(
            String username,
            String hashedPassphrase) {
        LocalDateTime now = LocalDateTime.now();
        return new UserAccount(
                USER_ID,
                username,
                "tester",
                hashedPassphrase,
                now,
                now);
    }

    private static JwtProperties jwtProperties() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(
                "test-jwt-secret-key-must-be-at-least-32-bytes");
        properties.setIssuer("orbone");
        properties.setAudience("orbone-web");
        return properties;
    }
}
