package com.orbone.server.auth.jwt;

import io.jsonwebtoken.ClaimJwtException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class JwtProvider {

  private final JwtProperties properties;
  private final Clock clock;

  @Autowired
  public JwtProvider(JwtProperties properties) {
    this(properties, Clock.systemUTC());
  }

  JwtProvider(JwtProperties properties, Clock clock) {
    this.properties = properties;
    this.clock = clock;
  }

  public String createAccessToken(String userId) {
    Instant issuedAt = Instant.now(clock);
    Instant expiresAt = issuedAt.plus(properties.getAccessTokenTtl());

    return Jwts.builder()
        .issuer(properties.getIssuer())
        .subject(userId)
        .audience()
        .add(properties.getAudience())
        .and()
        .id(UUID.randomUUID().toString())
        .issuedAt(Date.from(issuedAt))
        .expiration(Date.from(expiresAt))
        .signWith(Keys.hmacShaKeyFor(secretBytes()), Jwts.SIG.HS256)
        .compact();
  }

  public boolean validateToken(String token) {
    return validateAccessToken(token).isValid();
  }

  public JwtValidationResult validateAccessToken(String token) {
    try {
      JwtClaims claims = toJwtClaims(parseClaims(token));
      if (!hasRequiredClaims(claims)) {
        return JwtValidationResult.invalid(AccessTokenFailureReason.INVALID_CLAIMS);
      }
      return JwtValidationResult.valid(claims);
    } catch (ExpiredJwtException exception) {
      return JwtValidationResult.invalid(AccessTokenFailureReason.EXPIRED);
    } catch (SignatureException exception) {
      return JwtValidationResult.invalid(AccessTokenFailureReason.INVALID_SIGNATURE);
    } catch (ClaimJwtException exception) {
      return JwtValidationResult.invalid(AccessTokenFailureReason.INVALID_CLAIMS);
    } catch (MalformedJwtException | IllegalArgumentException exception) {
      return JwtValidationResult.invalid(AccessTokenFailureReason.MALFORMED);
    } catch (UnsupportedJwtException exception) {
      return JwtValidationResult.invalid(AccessTokenFailureReason.UNSUPPORTED);
    } catch (JwtException exception) {
      return JwtValidationResult.invalid(AccessTokenFailureReason.UNKNOWN);
    }
  }

  public JwtClaims parseAccessToken(String token) {
    return toJwtClaims(parseClaims(token));
  }

  private JwtClaims toJwtClaims(Claims claims) {
    return new JwtClaims(
        claims.getSubject(),
        claims.getIssuer(),
        claims.getAudience().stream().findFirst().orElse(null),
        claims.getId(),
        claims.getIssuedAt() == null ? null : claims.getIssuedAt().toInstant(),
        claims.getExpiration() == null ? null : claims.getExpiration().toInstant());
  }

  private boolean hasRequiredClaims(JwtClaims claims) {
    return claims.subject() != null
        && !claims.subject().isBlank()
        && claims.tokenId() != null
        && !claims.tokenId().isBlank()
        && claims.issuedAt() != null
        && claims.expiresAt() != null;
  }

  public String getSubject(String token) {
    return parseClaims(token).getSubject();
  }

  private Claims parseClaims(String token) {
    return Jwts.parser()
        .verifyWith(Keys.hmacShaKeyFor(secretBytes()))
        .clock(() -> Date.from(Instant.now(clock)))
        .requireIssuer(properties.getIssuer())
        .requireAudience(properties.getAudience())
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }

  private byte[] secretBytes() {
    return properties.getSecret().getBytes(StandardCharsets.UTF_8);
  }
}
