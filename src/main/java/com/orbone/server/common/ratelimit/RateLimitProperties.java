package com.orbone.server.common.ratelimit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.rate-limit")
public record RateLimitProperties(
    boolean enabled,
    @Min(1) long maximumCacheSize,
    @NotNull Duration expireAfterAccess,
    @Valid @NotNull ClientIp clientIp,
    @Valid @NotNull Policy loginIp,
    @Valid @NotNull Policy loginAccount,
    @Valid @NotNull Policy register,
    @Valid @NotNull Policy refresh,
    @Valid @NotNull Policy accountSensitive,
    @Valid @NotNull Policy solutionCreate,
    @Valid @NotNull Policy solutionUpdate,
    @Valid @NotNull Policy solutionDeleteRestore,
    @Valid @NotNull Policy groupStandard,
    @Valid @NotNull Policy groupSensitive) {

  public record ClientIp(boolean trustForwardedHeaders, @NotBlank String forwardedHeader) {}

  public record Policy(@Valid @NotEmpty List<Window> limits) {

    public Policy {
      limits = limits == null ? List.of() : List.copyOf(limits);
    }
  }

  public record Window(@Min(1) int maximumRequests, @NotNull Duration duration) {

    public Window {
      if (duration != null && (duration.isZero() || duration.isNegative())) {
        throw new IllegalArgumentException("Rate limit duration must be positive.");
      }
    }
  }
}
