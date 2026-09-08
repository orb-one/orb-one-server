package com.orbone.server.common.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.orbone.server.common.ratelimit.RateLimitProperties.Policy;
import com.orbone.server.common.ratelimit.RateLimitProperties.Window;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Base64;
import java.util.Comparator;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class RateLimiter {

  private final boolean enabled;
  private final Cache<String, RequestHistory> requestHistories;
  private final Clock clock;

  @Autowired
  public RateLimiter(RateLimitProperties properties) {
    this(
        properties.enabled(),
        Caffeine.newBuilder()
            .maximumSize(properties.maximumCacheSize())
            .expireAfterAccess(properties.expireAfterAccess())
            .build(),
        Clock.systemUTC());
  }

  RateLimiter(boolean enabled, Cache<String, RequestHistory> requestHistories, Clock clock) {
    this.enabled = enabled;
    this.requestHistories = requestHistories;
    this.clock = clock;
  }

  public void enforce(Attempt... attempts) {
    if (!enabled) {
      return;
    }

    Instant now = clock.instant();
    long retryAfterSeconds =
        Arrays.stream(attempts).mapToLong(attempt -> record(attempt, now)).max().orElse(0);
    if (retryAfterSeconds > 0) {
      throw new RateLimitExceededException(retryAfterSeconds);
    }
  }

  public void enforceExisting(Attempt attempt) {
    if (!enabled) {
      return;
    }

    RequestHistory requestHistory = requestHistories.getIfPresent(cacheKey(attempt));
    if (requestHistory == null) {
      return;
    }

    long retryAfterSeconds = requestHistory.retryAfter(attempt.policy(), clock.instant(), false);
    if (retryAfterSeconds > 0) {
      throw new RateLimitExceededException(retryAfterSeconds);
    }
  }

  private long record(Attempt attempt, Instant now) {
    RequestHistory requestHistory =
        requestHistories.get(cacheKey(attempt), ignored -> new RequestHistory());
    return requestHistory.retryAfter(attempt.policy(), now, true);
  }

  private String cacheKey(Attempt attempt) {
    return attempt.policyName() + ':' + hash(attempt.identifier());
  }

  private String hash(String value) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
      return Base64.getUrlEncoder().withoutPadding().encodeToString(hashed);
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 algorithm is not available.", exception);
    }
  }

  public record Attempt(String policyName, String identifier, Policy policy) {

    public Attempt {
      if (policyName == null || policyName.isBlank()) {
        throw new IllegalArgumentException("Rate limit policy name must not be blank.");
      }
      if (identifier == null || identifier.isBlank()) {
        throw new IllegalArgumentException("Rate limit identifier must not be blank.");
      }
      Objects.requireNonNull(policy, "Rate limit policy must not be null.");
    }
  }

  static final class RequestHistory {

    private final ArrayDeque<Instant> requests = new ArrayDeque<>();

    synchronized long retryAfter(Policy policy, Instant now, boolean recordIfAllowed) {
      Duration longestDuration =
          policy.limits().stream()
              .map(Window::duration)
              .max(Comparator.naturalOrder())
              .orElseThrow();
      Instant oldestRelevant = now.minus(longestDuration);
      while (!requests.isEmpty() && !requests.peekFirst().isAfter(oldestRelevant)) {
        requests.removeFirst();
      }

      long retryAfterSeconds = 0;
      for (Window limit : policy.limits()) {
        Instant windowStart = now.minus(limit.duration());
        long requestCount =
            requests.stream().filter(requestedAt -> requestedAt.isAfter(windowStart)).count();
        if (requestCount >= limit.maximumRequests()) {
          Instant oldestInWindow =
              requests.stream()
                  .filter(requestedAt -> requestedAt.isAfter(windowStart))
                  .findFirst()
                  .orElseThrow();
          Duration remaining = Duration.between(now, oldestInWindow.plus(limit.duration()));
          long seconds = remaining.getSeconds() + (remaining.getNano() > 0 ? 1 : 0);
          retryAfterSeconds = Math.max(retryAfterSeconds, Math.max(1, seconds));
        }
      }

      if (retryAfterSeconds == 0 && recordIfAllowed) {
        requests.addLast(now);
      }
      return retryAfterSeconds;
    }
  }
}
