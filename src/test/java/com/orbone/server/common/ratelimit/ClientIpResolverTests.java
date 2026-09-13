package com.orbone.server.common.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientIpResolverTests {

  @Test
  void ignoresForwardedHeaderByDefault() {
    ClientIpResolver resolver =
        new ClientIpResolver(RateLimitTestProperties.withClientIp(false, "CF-Connecting-IP"));
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRemoteAddr("172.20.0.1");
    request.addHeader("CF-Connecting-IP", "203.0.113.10");

    assertThat(resolver.resolve(request)).isEqualTo("172.20.0.1");
  }

  @Test
  void usesConfiguredHeaderWhenTrusted() {
    ClientIpResolver resolver =
        new ClientIpResolver(RateLimitTestProperties.withClientIp(true, "CF-Connecting-IP"));
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRemoteAddr("172.20.0.1");
    request.addHeader("CF-Connecting-IP", "203.0.113.10");

    assertThat(resolver.resolve(request)).isEqualTo("203.0.113.10");
  }

  @Test
  void rejectsInvalidTrustedHeaderValue() {
    ClientIpResolver resolver =
        new ClientIpResolver(RateLimitTestProperties.withClientIp(true, "CF-Connecting-IP"));
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRemoteAddr("172.20.0.1");
    request.addHeader("CF-Connecting-IP", "not-an-ip");

    assertThat(resolver.resolve(request)).isEqualTo("172.20.0.1");
  }

  @Test
  void rejectsOutOfRangeIpv4HeaderValue() {
    ClientIpResolver resolver =
        new ClientIpResolver(RateLimitTestProperties.withClientIp(true, "CF-Connecting-IP"));
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRemoteAddr("172.20.0.1");
    request.addHeader("CF-Connecting-IP", "999.0.0.1");

    assertThat(resolver.resolve(request)).isEqualTo("172.20.0.1");
  }
}
