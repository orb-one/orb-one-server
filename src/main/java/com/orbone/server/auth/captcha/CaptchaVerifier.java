package com.orbone.server.auth.captcha;

import com.orbone.server.common.ratelimit.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class CaptchaVerifier {

  private final CaptchaProperties properties;
  private final TurnstileClient turnstileClient;
  private final ClientIpResolver clientIpResolver;
  private final Set<String> allowedHostnames;

  CaptchaVerifier(
      CaptchaProperties properties,
      TurnstileClient turnstileClient,
      ClientIpResolver clientIpResolver) {
    this.properties = properties;
    this.turnstileClient = turnstileClient;
    this.clientIpResolver = clientIpResolver;
    this.allowedHostnames =
        properties.allowedHostnames().stream()
            .map(hostname -> hostname.trim().toLowerCase(Locale.ROOT))
            .collect(Collectors.toUnmodifiableSet());
  }

  public void verify(String token, String expectedAction, HttpServletRequest request) {
    if (!properties.required()) {
      return;
    }
    if (!StringUtils.hasText(token) || token.length() > 2048) {
      throw new CaptchaInvalidException();
    }

    TurnstileResponse response = turnstileClient.verify(token, clientIpResolver.resolve(request));
    if (response == null
        || !response.success()
        || !expectedAction.equals(response.action())
        || response.hostname() == null
        || !allowedHostnames.contains(response.hostname().toLowerCase(Locale.ROOT))) {
      throw new CaptchaInvalidException();
    }
  }
}
