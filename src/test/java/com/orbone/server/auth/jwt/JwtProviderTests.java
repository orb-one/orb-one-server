package com.orbone.server.auth.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Date;
import org.junit.jupiter.api.Test;

class JwtProviderTests {

  private static final String SECRET = "test-jwt-secret-key-must-be-at-least-32-bytes";
  private static final Instant NOW = Instant.parse("2026-07-04T00:00:00Z");

  @Test
  void createAccessTokenIncludesConfiguredClaims() {
    JwtProvider jwtProvider =
        new JwtProvider(jwtProperties(Duration.ofMinutes(30)), Clock.fixed(NOW, ZoneOffset.UTC));

    String token = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    JwtClaims claims = jwtProvider.parseAccessToken(token);

    assertThat(decodedHeader(token)).contains("\"alg\":\"HS256\"");
    assertThat(claims.subject()).isEqualTo("00000000-0000-0000-0000-000000000001");
    assertThat(claims.issuer()).isEqualTo("orbone");
    assertThat(claims.audience()).isEqualTo("orbone-web");
    assertThat(claims.tokenId()).isNotBlank();
    assertThat(claims.issuedAt()).isEqualTo(NOW);
    assertThat(claims.expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(30)));
  }

  @Test
  void validateTokenReturnsTrueForValidToken() {
    JwtProvider jwtProvider =
        new JwtProvider(jwtProperties(Duration.ofMinutes(30)), Clock.fixed(NOW, ZoneOffset.UTC));

    String token = jwtProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    assertThat(jwtProvider.validateToken(token)).isTrue();
  }

  @Test
  void validateTokenReturnsFalseForInvalidToken() {
    JwtProvider jwtProvider =
        new JwtProvider(jwtProperties(Duration.ofMinutes(30)), Clock.fixed(NOW, ZoneOffset.UTC));

    assertThat(jwtProvider.validateToken("invalid-token")).isFalse();
    assertThat(jwtProvider.validateAccessToken("invalid-token").failureReason())
        .isEqualTo(AccessTokenFailureReason.MALFORMED);
  }

  @Test
  void validateTokenReturnsFalseForExpiredToken() {
    JwtProperties properties = jwtProperties(Duration.ofMinutes(30));
    JwtProvider issuingProvider = new JwtProvider(properties, Clock.fixed(NOW, ZoneOffset.UTC));
    JwtProvider validatingProvider =
        new JwtProvider(properties, Clock.fixed(NOW.plus(Duration.ofMinutes(31)), ZoneOffset.UTC));

    String token = issuingProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    assertThat(validatingProvider.validateToken(token)).isFalse();
    assertThat(validatingProvider.validateAccessToken(token).failureReason())
        .isEqualTo(AccessTokenFailureReason.EXPIRED);
  }

  @Test
  void parseAccessTokenRejectsWrongAudience() {
    JwtProvider issuingProvider =
        new JwtProvider(jwtProperties(Duration.ofMinutes(30)), Clock.fixed(NOW, ZoneOffset.UTC));
    JwtProvider validatingProvider =
        new JwtProvider(
            jwtPropertiesWithAudience("other-client"), Clock.fixed(NOW, ZoneOffset.UTC));

    String token = issuingProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    assertThatThrownBy(() -> validatingProvider.parseAccessToken(token))
        .isInstanceOf(RuntimeException.class);
    assertThat(validatingProvider.validateAccessToken(token).failureReason())
        .isEqualTo(AccessTokenFailureReason.INVALID_CLAIMS);
  }

  @Test
  void classifiesTokenSignedWithDifferentSecret() {
    JwtProvider issuingProvider =
        new JwtProvider(jwtProperties(Duration.ofMinutes(30)), Clock.fixed(NOW, ZoneOffset.UTC));
    JwtProperties otherProperties = jwtProperties(Duration.ofMinutes(30));
    otherProperties.setSecret("different-test-secret-key-must-be-at-least-32-bytes");
    JwtProvider validatingProvider =
        new JwtProvider(otherProperties, Clock.fixed(NOW, ZoneOffset.UTC));

    String token = issuingProvider.createAccessToken("00000000-0000-0000-0000-000000000001");

    assertThat(validatingProvider.validateAccessToken(token).failureReason())
        .isEqualTo(AccessTokenFailureReason.INVALID_SIGNATURE);
  }

  @Test
  void classifiesSignedTokenWithMissingRequiredClaims() {
    JwtProvider jwtProvider =
        new JwtProvider(jwtProperties(Duration.ofMinutes(30)), Clock.fixed(NOW, ZoneOffset.UTC));
    String token =
        Jwts.builder()
            .issuer("orbone")
            .audience()
            .add("orbone-web")
            .and()
            .issuedAt(Date.from(NOW))
            .expiration(Date.from(NOW.plus(Duration.ofMinutes(30))))
            .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
            .compact();

    assertThat(jwtProvider.validateAccessToken(token).failureReason())
        .isEqualTo(AccessTokenFailureReason.INVALID_CLAIMS);
  }

  private static JwtProperties jwtProperties(Duration accessTokenTtl) {
    JwtProperties properties = new JwtProperties();
    properties.setSecret(SECRET);
    properties.setIssuer("orbone");
    properties.setAudience("orbone-web");
    properties.setAccessTokenTtl(accessTokenTtl);
    return properties;
  }

  private static JwtProperties jwtPropertiesWithAudience(String audience) {
    JwtProperties properties = jwtProperties(Duration.ofMinutes(30));
    properties.setAudience(audience);
    return properties;
  }

  private static String decodedHeader(String token) {
    String encodedHeader = token.split("\\.")[0];
    byte[] decodedHeader = Base64.getUrlDecoder().decode(encodedHeader);
    return new String(decodedHeader, StandardCharsets.UTF_8);
  }
}
