package com.orbone.server.auth.captcha;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

final class CloudflareTurnstileClient implements TurnstileClient {

  private static final Logger log = LoggerFactory.getLogger(CloudflareTurnstileClient.class);

  private final RestClient restClient;
  private final CaptchaProperties properties;

  CloudflareTurnstileClient(RestClient restClient, CaptchaProperties properties) {
    this.restClient = restClient;
    this.properties = properties;
  }

  @Override
  public TurnstileResponse verify(String token, String remoteIp) {
    MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
    form.add("secret", properties.secretKey());
    form.add("response", token);
    form.add("remoteip", remoteIp);

    try {
      return restClient
          .post()
          .uri(properties.siteverifyUrl())
          .contentType(MediaType.APPLICATION_FORM_URLENCODED)
          .body(form)
          .retrieve()
          .body(TurnstileResponse.class);
    } catch (RestClientException exception) {
      log.warn("Cloudflare Turnstile validation request failed");
      throw new CaptchaInvalidException();
    }
  }
}
