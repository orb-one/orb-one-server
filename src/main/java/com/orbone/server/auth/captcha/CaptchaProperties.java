package com.orbone.server.auth.captcha;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.captcha")
public record CaptchaProperties(
    boolean required,
    String secretKey,
    @NotNull URI siteverifyUrl,
    @NotNull Duration timeout,
    @NotNull List<String> allowedHostnames) {

  @AssertTrue(message = "CAPTCHA secret key and allowed hostnames are required")
  public boolean isValidWhenRequired() {
    return !required
        || (StringUtils.hasText(secretKey)
            && allowedHostnames.stream().anyMatch(StringUtils::hasText)
            && !timeout.isNegative()
            && !timeout.isZero());
  }
}
