package com.orbone.server.auth.jwt;

import java.time.Instant;

public record JwtClaims(
        String subject,
        String issuer,
        String audience,
        String tokenId,
        Instant issuedAt,
        Instant expiresAt
) {
}
