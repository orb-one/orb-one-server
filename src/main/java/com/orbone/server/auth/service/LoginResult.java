package com.orbone.server.auth.service;

public record LoginResult(
        String accessToken,
        String refreshToken
) {
}
