package com.orbone.server.common.ratelimit;

import com.orbone.server.common.ratelimit.RateLimitProperties.ClientIp;
import com.orbone.server.common.ratelimit.RateLimitProperties.Policy;
import com.orbone.server.common.ratelimit.RateLimitProperties.Window;
import java.time.Duration;
import java.util.List;

public final class RateLimitTestProperties {

  private RateLimitTestProperties() {}

  public static RateLimitProperties withLimit(int maximumRequests) {
    Policy policy = policy(maximumRequests, Duration.ofMinutes(1));
    return new RateLimitProperties(
        true,
        10_000,
        Duration.ofDays(2),
        new ClientIp(false, "CF-Connecting-IP"),
        policy,
        policy,
        policy,
        policy,
        policy,
        policy,
        policy,
        policy,
        policy,
        policy);
  }

  public static RateLimitProperties withClientIp(
      boolean trustForwardedHeaders, String forwardedHeader) {
    RateLimitProperties properties = withLimit(10);
    return new RateLimitProperties(
        properties.enabled(),
        properties.maximumCacheSize(),
        properties.expireAfterAccess(),
        new ClientIp(trustForwardedHeaders, forwardedHeader),
        properties.loginIp(),
        properties.loginAccount(),
        properties.register(),
        properties.refresh(),
        properties.accountSensitive(),
        properties.solutionCreate(),
        properties.solutionUpdate(),
        properties.solutionDeleteRestore(),
        properties.groupStandard(),
        properties.groupSensitive());
  }

  public static Policy policy(int maximumRequests, Duration duration) {
    return new Policy(List.of(new Window(maximumRequests, duration)));
  }
}
