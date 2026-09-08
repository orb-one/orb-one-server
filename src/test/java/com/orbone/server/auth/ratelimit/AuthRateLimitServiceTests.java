package com.orbone.server.auth.ratelimit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.orbone.server.auth.service.RefreshTokenService;
import com.orbone.server.common.ratelimit.ClientIpResolver;
import com.orbone.server.common.ratelimit.RateLimitExceededException;
import com.orbone.server.common.ratelimit.RateLimitProperties;
import com.orbone.server.common.ratelimit.RateLimitTestProperties;
import com.orbone.server.common.ratelimit.RateLimiter;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockHttpServletRequest;

class AuthRateLimitServiceTests {

  @Test
  @SuppressWarnings("unchecked")
  void rotatedTokensShareTokenFamilyLimit() {
    RateLimitProperties properties = RateLimitTestProperties.withLimit(1);
    RefreshTokenService refreshTokenService = mock(RefreshTokenService.class);
    ObjectProvider<RefreshTokenService> provider = mock(ObjectProvider.class);
    when(provider.getIfAvailable()).thenReturn(refreshTokenService);
    when(refreshTokenService.findTokenFamilyId("first-token"))
        .thenReturn(Optional.of("10000000-0000-0000-0000-000000000001"));
    when(refreshTokenService.findTokenFamilyId("rotated-token"))
        .thenReturn(Optional.of("10000000-0000-0000-0000-000000000001"));
    AuthRateLimitService service = service(properties, provider);

    service.checkRefresh("first-token", request("192.0.2.10"));

    assertThatThrownBy(() -> service.checkRefresh("rotated-token", request("192.0.2.10")))
        .isInstanceOf(RateLimitExceededException.class);
  }

  @Test
  @SuppressWarnings("unchecked")
  void invalidRefreshAttemptsAreBlockedBeforeRepeatedRepositoryLookup() {
    RateLimitProperties properties = RateLimitTestProperties.withLimit(1);
    RefreshTokenService refreshTokenService = mock(RefreshTokenService.class);
    ObjectProvider<RefreshTokenService> provider = mock(ObjectProvider.class);
    when(provider.getIfAvailable()).thenReturn(refreshTokenService);
    when(refreshTokenService.findTokenFamilyId("invalid-token")).thenReturn(Optional.empty());
    AuthRateLimitService service = service(properties, provider);

    service.checkRefresh("invalid-token", request("192.0.2.20"));

    assertThatThrownBy(() -> service.checkRefresh("another-token", request("192.0.2.20")))
        .isInstanceOf(RateLimitExceededException.class);
    verify(provider, times(1)).getIfAvailable();
    verify(refreshTokenService, times(1)).findTokenFamilyId("invalid-token");
  }

  private AuthRateLimitService service(
      RateLimitProperties properties, ObjectProvider<RefreshTokenService> provider) {
    return new AuthRateLimitService(
        new RateLimiter(properties), properties, new ClientIpResolver(properties), provider);
  }

  private MockHttpServletRequest request(String remoteAddress) {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRemoteAddr(remoteAddress);
    return request;
  }
}
