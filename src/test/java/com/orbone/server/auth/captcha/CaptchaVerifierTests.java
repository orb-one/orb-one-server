package com.orbone.server.auth.captcha;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.orbone.server.common.ratelimit.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class CaptchaVerifierTests {

  private final TurnstileClient turnstileClient = mock(TurnstileClient.class);
  private final ClientIpResolver clientIpResolver = mock(ClientIpResolver.class);
  private final HttpServletRequest request = mock(HttpServletRequest.class);

  @Test
  void acceptsSuccessfulResponseWithMatchingActionAndHostname() {
    CaptchaVerifier verifier = verifier(true);
    when(clientIpResolver.resolve(request)).thenReturn("192.0.2.10");
    when(turnstileClient.verify("valid-token", "192.0.2.10"))
        .thenReturn(new TurnstileResponse(true, "localhost", "login", List.of()));

    assertThatCode(() -> verifier.verify("valid-token", "login", request))
        .doesNotThrowAnyException();
  }

  @Test
  void rejectsFailedResponse() {
    CaptchaVerifier verifier = verifier(true);
    when(clientIpResolver.resolve(request)).thenReturn("192.0.2.10");
    when(turnstileClient.verify("invalid-token", "192.0.2.10"))
        .thenReturn(new TurnstileResponse(false, null, null, List.of("invalid-input-response")));

    assertThatThrownBy(() -> verifier.verify("invalid-token", "login", request))
        .isInstanceOf(CaptchaInvalidException.class);
  }

  @Test
  void rejectsMissingTokenWithoutCallingCloudflare() {
    CaptchaVerifier verifier = verifier(true);

    assertThatThrownBy(() -> verifier.verify(null, "login", request))
        .isInstanceOf(CaptchaInvalidException.class);
    assertThatThrownBy(() -> verifier.verify("  ", "login", request))
        .isInstanceOf(CaptchaInvalidException.class);
    verifyNoInteractions(turnstileClient, clientIpResolver);
  }

  @Test
  void rejectsExpiredOrReusedToken() {
    CaptchaVerifier verifier = verifier(true);
    when(clientIpResolver.resolve(request)).thenReturn("192.0.2.10");
    when(turnstileClient.verify("spent-token", "192.0.2.10"))
        .thenReturn(new TurnstileResponse(false, null, null, List.of("timeout-or-duplicate")));

    assertThatThrownBy(() -> verifier.verify("spent-token", "login", request))
        .isInstanceOf(CaptchaInvalidException.class);
  }

  @Test
  void rejectsActionMismatch() {
    CaptchaVerifier verifier = verifier(true);
    when(clientIpResolver.resolve(request)).thenReturn("192.0.2.10");
    when(turnstileClient.verify("valid-token", "192.0.2.10"))
        .thenReturn(new TurnstileResponse(true, "localhost", "register", List.of()));

    assertThatThrownBy(() -> verifier.verify("valid-token", "login", request))
        .isInstanceOf(CaptchaInvalidException.class);
  }

  @Test
  void rejectsHostnameMismatch() {
    CaptchaVerifier verifier = verifier(true);
    when(clientIpResolver.resolve(request)).thenReturn("192.0.2.10");
    when(turnstileClient.verify("valid-token", "192.0.2.10"))
        .thenReturn(new TurnstileResponse(true, "evil.example", "login", List.of()));

    assertThatThrownBy(() -> verifier.verify("valid-token", "login", request))
        .isInstanceOf(CaptchaInvalidException.class);
  }

  @Test
  void skipsRemoteValidationWhenNotRequired() {
    CaptchaVerifier verifier = verifier(false);

    assertThatCode(() -> verifier.verify("token", "login", request)).doesNotThrowAnyException();
    verifyNoInteractions(turnstileClient, clientIpResolver);
  }

  private CaptchaVerifier verifier(boolean required) {
    CaptchaProperties properties =
        new CaptchaProperties(
            required,
            "secret-key",
            URI.create("https://challenges.cloudflare.com/turnstile/v0/siteverify"),
            Duration.ofSeconds(5),
            List.of("localhost"));
    return new CaptchaVerifier(properties, turnstileClient, clientIpResolver);
  }
}
