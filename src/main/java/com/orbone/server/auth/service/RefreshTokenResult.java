package com.orbone.server.auth.service;

public record RefreshTokenResult(
        String token,
        String userId
) {
}
