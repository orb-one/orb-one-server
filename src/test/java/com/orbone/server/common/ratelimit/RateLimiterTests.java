package com.orbone.server.common.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.orbone.server.common.ratelimit.RateLimiter.Attempt;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class RateLimiterTests {

  @Test
  void allowsConfiguredRequestsAndThenReturnsRetryAfter() {
    MutableClock clock = new MutableClock();
    RateLimiter rateLimiter = rateLimiter(true, clock);
    Attempt attempt =
        new Attempt(
            "login-account",
            "user@example.com",
            RateLimitTestProperties.policy(3, Duration.ofMinutes(1)));

    for (int index = 0; index < 3; index++) {
      assertThatCode(() -> rateLimiter.enforce(attempt)).doesNotThrowAnyException();
    }

    assertThatThrownBy(() -> rateLimiter.enforce(attempt))
        .isInstanceOfSatisfying(
            RateLimitExceededException.class,
            exception -> assertThat(exception.retryAfterSeconds()).isEqualTo(60));
  }

  @Test
  void releasesRequestAtSlidingWindowBoundary() {
    MutableClock clock = new MutableClock();
    RateLimiter rateLimiter = rateLimiter(true, clock);
    Attempt attempt =
        new Attempt(
            "register-ip", "192.0.2.10", RateLimitTestProperties.policy(1, Duration.ofMinutes(10)));
    rateLimiter.enforce(attempt);

    clock.advance(Duration.ofMinutes(10));

    assertThatCode(() -> rateLimiter.enforce(attempt)).doesNotThrowAnyException();
  }

  @Test
  void keepsIdentifiersIndependent() {
    RateLimiter rateLimiter = rateLimiter(true, new MutableClock());
    RateLimitProperties.Policy policy = RateLimitTestProperties.policy(1, Duration.ofMinutes(1));
    rateLimiter.enforce(new Attempt("login-account", "first@example.com", policy));

    assertThatCode(
            () -> rateLimiter.enforce(new Attempt("login-account", "second@example.com", policy)))
        .doesNotThrowAnyException();
  }

  @Test
  void disabledLimiterDoesNotRecordOrReject() {
    RateLimiter rateLimiter = rateLimiter(false, new MutableClock());
    Attempt attempt =
        new Attempt(
            "login-account",
            "user@example.com",
            RateLimitTestProperties.policy(1, Duration.ofMinutes(1)));

    for (int index = 0; index < 10; index++) {
      assertThatCode(() -> rateLimiter.enforce(attempt)).doesNotThrowAnyException();
    }
  }

  @Test
  void retryAfterUsesLongestExceededWindow() {
    RateLimiter rateLimiter = rateLimiter(true, new MutableClock());
    RateLimitProperties.Policy policy =
        new RateLimitProperties.Policy(
            List.of(
                new RateLimitProperties.Window(1, Duration.ofMinutes(1)),
                new RateLimitProperties.Window(1, Duration.ofHours(1))));
    Attempt attempt = new Attempt("account-sensitive", "user-id", policy);
    rateLimiter.enforce(attempt);

    assertThatThrownBy(() -> rateLimiter.enforce(attempt))
        .isInstanceOfSatisfying(
            RateLimitExceededException.class,
            exception -> assertThat(exception.retryAfterSeconds()).isEqualTo(3600));
  }

  @Test
  void concurrentRequestsDoNotExceedConfiguredMaximum() throws Exception {
    int maximumRequests = 5;
    int concurrentRequests = 20;
    RateLimiter rateLimiter = rateLimiter(true, new MutableClock());
    Attempt attempt =
        new Attempt(
            "solution-create",
            "user-id",
            RateLimitTestProperties.policy(maximumRequests, Duration.ofMinutes(1)));
    ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
    CountDownLatch start = new CountDownLatch(1);
    AtomicInteger allowed = new AtomicInteger();
    List<Future<?>> futures = new ArrayList<>();

    try {
      for (int index = 0; index < concurrentRequests; index++) {
        futures.add(
            executor.submit(
                () -> {
                  start.await();
                  try {
                    rateLimiter.enforce(attempt);
                    allowed.incrementAndGet();
                  } catch (RateLimitExceededException ignored) {
                    // Expected after the configured maximum is consumed.
                  }
                  return null;
                }));
      }
      start.countDown();
      for (Future<?> future : futures) {
        future.get();
      }
    } finally {
      executor.shutdownNow();
    }

    assertThat(allowed).hasValue(maximumRequests);
  }

  private RateLimiter rateLimiter(boolean enabled, Clock clock) {
    Cache<String, RateLimiter.RequestHistory> cache = Caffeine.newBuilder().build();
    return new RateLimiter(enabled, cache, clock);
  }

  private static final class MutableClock extends Clock {

    private Instant instant = Instant.parse("2026-09-08T00:00:00Z");

    void advance(Duration duration) {
      instant = instant.plus(duration);
    }

    @Override
    public ZoneId getZone() {
      return ZoneId.of("UTC");
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return instant;
    }
  }
}
