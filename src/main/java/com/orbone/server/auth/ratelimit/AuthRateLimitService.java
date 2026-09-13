package com.orbone.server.auth.ratelimit;

import com.orbone.server.auth.service.RefreshTokenService;
import com.orbone.server.common.ratelimit.ClientIpResolver;
import com.orbone.server.common.ratelimit.RateLimitProperties;
import com.orbone.server.common.ratelimit.RateLimiter;
import com.orbone.server.common.ratelimit.RateLimiter.Attempt;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class AuthRateLimitService {

  private static final String LOGIN_IP_POLICY = "login-ip";
  private static final String LOGIN_ACCOUNT_POLICY = "login-account";
  private static final String REGISTER_POLICY = "register-ip";
  private static final String REFRESH_FAMILY_POLICY = "refresh-family";
  private static final String REFRESH_INVALID_IP_POLICY = "refresh-invalid-ip";

  private final RateLimiter rateLimiter;
  private final RateLimitProperties properties;
  private final ClientIpResolver clientIpResolver;
  private final ObjectProvider<RefreshTokenService> refreshTokenServiceProvider;

  public AuthRateLimitService(
      RateLimiter rateLimiter,
      RateLimitProperties properties,
      ClientIpResolver clientIpResolver,
      ObjectProvider<RefreshTokenService> refreshTokenServiceProvider) {
    this.rateLimiter = rateLimiter;
    this.properties = properties;
    this.clientIpResolver = clientIpResolver;
    this.refreshTokenServiceProvider = refreshTokenServiceProvider;
  }

  public void checkLogin(String email, HttpServletRequest request) {
    String clientIp = clientIpResolver.resolve(request);
    String normalizedEmail = email.strip().toLowerCase(Locale.ROOT);
    rateLimiter.enforce(
        new Attempt(LOGIN_IP_POLICY, clientIp, properties.loginIp()),
        new Attempt(LOGIN_ACCOUNT_POLICY, normalizedEmail, properties.loginAccount()));
  }

  public void checkRegister(HttpServletRequest request) {
    rateLimiter.enforce(
        new Attempt(REGISTER_POLICY, clientIpResolver.resolve(request), properties.register()));
  }

  public void checkRefresh(String refreshToken, HttpServletRequest request) {
    String clientIp = clientIpResolver.resolve(request);
    Attempt invalidTokenIpAttempt =
        new Attempt(REFRESH_INVALID_IP_POLICY, clientIp, properties.refresh());
    rateLimiter.enforceExisting(invalidTokenIpAttempt);

    Optional<String> tokenFamilyId = tokenFamilyId(refreshToken);
    if (tokenFamilyId.isPresent()) {
      rateLimiter.enforce(
          new Attempt(REFRESH_FAMILY_POLICY, tokenFamilyId.orElseThrow(), properties.refresh()));
      return;
    }

    rateLimiter.enforce(invalidTokenIpAttempt);
  }

  private Optional<String> tokenFamilyId(String refreshToken) {
    if (!StringUtils.hasText(refreshToken)) {
      return Optional.empty();
    }

    RefreshTokenService refreshTokenService = refreshTokenServiceProvider.getIfAvailable();
    return refreshTokenService == null
        ? Optional.empty()
        : refreshTokenService.findTokenFamilyId(refreshToken);
  }
}
