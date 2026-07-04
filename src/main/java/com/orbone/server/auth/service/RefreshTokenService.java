package com.orbone.server.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.orbone.server.auth.cookie.AuthCookieProperties;
import com.orbone.server.auth.entity.RefreshToken;
import com.orbone.server.auth.entity.UserAccount;
import com.orbone.server.auth.repository.RefreshTokenRepository;

@Service
@Profile("db")
public class RefreshTokenService {

    private static final int TOKEN_BYTE_LENGTH = 64;

    private final RefreshTokenRepository refreshTokenRepository;
    private final Duration refreshTokenTtl;
    private final SecureRandom secureRandom;

    @Autowired
    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            AuthCookieProperties authCookieProperties) {
        this(
                refreshTokenRepository,
                authCookieProperties.getRefreshMaxAge(),
                new SecureRandom());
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
        String token = generateToken();
        String tokenHash = hash(token);
        RefreshToken refreshToken = RefreshToken.create(
                userAccount,
                tokenHash,
                UUID.randomUUID().toString(),
                LocalDateTime.now().plus(refreshTokenTtl));

        refreshTokenRepository.save(refreshToken);

        return new RefreshTokenResult(token);
    }

    String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(hashed);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is not available.",
                    exception);
        }
    }

    private String generateToken() {
        byte[] bytes = new byte[TOKEN_BYTE_LENGTH];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }
}
